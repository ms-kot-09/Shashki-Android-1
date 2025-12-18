package com.animeboard2d;

import android.content.Context;
import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.SystemClock;
import android.view.MotionEvent;
import android.view.SurfaceHolder;
import android.view.SurfaceView;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public final class GameView extends SurfaceView implements SurfaceHolder.Callback, Runnable {

  private enum Screen { MENU, GAME, SETTINGS }

  private final SurfaceHolder holder;
  private volatile boolean running = false;
  private Thread thread;

  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final SpriteStore sprites;
  private final Sfx sfx;
  private final SettingsStore prefs;

  private Screen screen = Screen.MENU;

  private Rules rules;
  private CheckersState state;

  // selection
  private int selX = -1, selY = -1;
  private List<Move> selMoves = new ArrayList<>();

  // UI rects
  private final UiButton btnPlay = new UiButton("btn_play.png");
  private final UiButton btnSettings = new UiButton("btn_settings.png");
  private final UiButton btnBack = new UiButton("btn_back.png");

  private final UiButton btnUndo = new UiButton("btn_undo.png");
  private final UiButton btnReset = new UiButton("btn_reset.png");
  private final UiButton btnSound = new UiButton("btn_sound_on.png");

  private final UiToggle tgMandatory = new UiToggle();
  private final UiToggle tgMax = new UiToggle();
  private final UiToggle tgTurkishStrike = new UiToggle();
  private final UiToggle tgReduce = new UiToggle();

  private final RectF langRect = new RectF();

  private final UiRow[] variantRows = new UiRow[5];

  // board layout
  private RectF boardRect = new RectF();
  private float cell = 1f;

  private long lastFrameMs = 0L;

  // undo
  private static final class Snapshot {
    final CheckersPiece[][] b;
    final Color turn;
    Snapshot(CheckersPiece[][] b, Color t){ this.b=b; this.turn=t; }
  }
  private final Deque<Snapshot> undo = new ArrayDeque<>();

  public GameView(Context ctx){
    super(ctx);
    holder = getHolder();
    holder.addCallback(this);

    sprites = new SpriteStore(ctx.getAssets());
    sfx = new Sfx(ctx);
    prefs = new SettingsStore(ctx);

    // init rules + state
    rules = Rules.preset(prefs.getVariant());
    rules.captureMandatory = prefs.getMandatoryCapture();
    rules.maxCaptureMandatory = prefs.getMaxCapture();
    rules.removeCapturedAtEndOfChain = prefs.getTurkishStrike();
    rules.reduceMotion = prefs.getReduceEffects();
    state = new CheckersState(rules);

    tgMandatory.on = rules.captureMandatory;
    tgMax.on = rules.maxCaptureMandatory;
    tgTurkishStrike.on = rules.removeCapturedAtEndOfChain;
    tgReduce.on = rules.reduceMotion;

    // variant rows
    variantRows[0] = new UiRow("ru.png", getStringRes(R.string.variant_russian), Rules.Variant.RUSSIAN);
    variantRows[1] = new UiRow("int.png", getStringRes(R.string.variant_international), Rules.Variant.INTERNATIONAL);
    variantRows[2] = new UiRow("en.png", getStringRes(R.string.variant_english), Rules.Variant.ENGLISH);
    variantRows[3] = new UiRow("th.png", getStringRes(R.string.variant_thai), Rules.Variant.THAI);
    variantRows[4] = new UiRow("tr.png", getStringRes(R.string.variant_turkish), Rules.Variant.TURKISH);

    setFocusable(true);
    setFocusableInTouchMode(true);
  }

  private String getStringRes(int id){
    Resources r = getResources();
    return r.getString(id);
  }

  @Override public void surfaceCreated(SurfaceHolder holder){
    running = true;
    thread = new Thread(this, "GameLoop");
    thread.start();
    sfx.playStart();
  }

  @Override public void surfaceDestroyed(SurfaceHolder holder){
    running = false;
    if(thread != null){
      try { thread.join(800); } catch (InterruptedException ignored) {}
    }
    sfx.release();
  }

  @Override public void surfaceChanged(SurfaceHolder holder, int format, int w, int h){}

  @Override public void run(){
    while(running){
      long now = SystemClock.uptimeMillis();
      if(lastFrameMs == 0) lastFrameMs = now;
      long dt = now - lastFrameMs;
      lastFrameMs = now;

      Canvas c = null;
      try {
        c = holder.lockCanvas();
        if(c != null){
          drawFrame(c, dt);
        }
      } finally {
        if(c != null) holder.unlockCanvasAndPost(c);
      }

      // cap ~60fps
      SystemClock.sleep(16);
    }
  }

  private void drawFrame(Canvas c, long dt){
    final int W = c.getWidth();
    final int H = c.getHeight();

    drawBackground(c, W, H);

    switch (screen){
      case MENU:
        drawMenu(c, W, H);
        break;
      case SETTINGS:
        drawSettings(c, W, H);
        break;
      case GAME:
        drawGame(c, W, H);
        break;
    }
  }

  private void drawBackground(Canvas c, int W, int H){
    Bitmap bg = sprites.bg();
    if(bg != null){
      Matrix m = new Matrix();
      float sx = (float)W / bg.getWidth();
      float sy = (float)H / bg.getHeight();
      float s = Math.max(sx, sy);
      float bw = bg.getWidth()*s;
      float bh = bg.getHeight()*s;
      m.postScale(s, s);
      m.postTranslate((W - bw)/2f, (H - bh)/2f);
      c.drawBitmap(bg, m, paint);
    } else {
      c.drawARGB(255, 20, 16, 30);
    }
  }

  private void drawPanelOpaque(Canvas c, RectF r){
    paint.setStyle(Paint.Style.FILL);
    paint.setColor(0xFF0E0B16); // 100% opaque (не просвечивает)
    c.drawRoundRect(r, dp(18), dp(18), paint);
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(dp(2));
    paint.setColor(0xFFBFA6FF);
    c.drawRoundRect(r, dp(18), dp(18), paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void drawMenu(Canvas c, int W, int H){
    float top = dp(48);
    RectF title = new RectF(dp(24), top, W-dp(24), top+dp(110));
    drawPanelOpaque(c, title);

    paint.setColor(0xFFFFFFFF);
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setTextSize(dp(34));
    c.drawText(getStringRes(R.string.app_name), title.centerX(), title.centerY()+dp(12), paint);

    float bw = W - dp(96);
    float bh = dp(84);
    float y = title.bottom + dp(44);
    btnPlay.layout(dp(48), y, dp(48)+bw, y+bh);
    btnSettings.layout(dp(48), y+bh+dp(20), dp(48)+bw, y+bh+dp(20)+bh);

    btnPlay.draw(c, sprites.ui(btnPlay.spriteName), getStringRes(R.string.menu_play), paint);
    btnSettings.draw(c, sprites.ui(btnSettings.spriteName), getStringRes(R.string.menu_settings), paint);

    // small subtitle
    paint.setTextSize(dp(18));
    paint.setColor(0xCCFFFFFF);
    c.drawText(variantLabel(rules.variant), W/2f, btnSettings.rect.bottom + dp(34), paint);
  }

  private String variantLabel(Rules.Variant v){
    switch (v){
      case INTERNATIONAL: return getStringRes(R.string.variant_international);
      case ENGLISH: return getStringRes(R.string.variant_english);
      case THAI: return getStringRes(R.string.variant_thai);
      case TURKISH: return getStringRes(R.string.variant_turkish);
      case RUSSIAN:
      default: return getStringRes(R.string.variant_russian);
    }
  }

  private void drawSettings(Canvas c, int W, int H){
    // FULL OPAQUE SCREEN (никаких призраков)
    paint.setColor(0xFF0E0B16);
    c.drawRect(0,0,W,H,paint);

    RectF head = new RectF(dp(24), dp(36), W-dp(24), dp(140));
    drawPanelOpaque(c, head);

    paint.setColor(0xFFFFFFFF);
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setTextSize(dp(34));
    c.drawText(getStringRes(R.string.app_name), head.centerX(), head.centerY()-dp(6), paint);
    paint.setTextSize(dp(18));
    paint.setColor(0xCCFFFFFF);
    c.drawText(getStringRes(R.string.settings_title), head.centerX(), head.centerY()+dp(26), paint);

    float y = head.bottom + dp(18);
    float rowH = dp(86);
    float pad = dp(14);

    for(int i=0;i<variantRows.length;i++){
      UiRow row = variantRows[i];
      RectF rr = new RectF(dp(24), y, W-dp(24), y+rowH);
      row.rect.set(rr);
      drawPanelOpaque(c, rr);

      Bitmap flag = sprites.flag(row.flagFile);
      if(flag != null){
        RectF fr = new RectF(rr.left+pad, rr.top+pad, rr.left+pad+rowH-pad*2, rr.bottom-pad);
        c.drawBitmap(flag, null, fr, paint);
      }

      paint.setColor(0xFFFFFFFF);
      paint.setTextAlign(Paint.Align.LEFT);
      paint.setTextSize(dp(20));
      c.drawText(row.title, rr.left + rowH, rr.centerY()+dp(7), paint);

      // highlight selected
      if(rules.variant == row.variant){
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(dp(3));
        paint.setColor(0xFF72E6FF);
        c.drawRoundRect(rr, dp(18), dp(18), paint);
        paint.setStyle(Paint.Style.FILL);
      }

      y += rowH + dp(12);
    }

    // toggles section
    float tTop = y + dp(10);
    float boxH = dp(78);

    RectF r1 = new RectF(dp(24), tTop, W-dp(24), tTop+boxH);
    RectF r2 = new RectF(dp(24), tTop+boxH+dp(12), W-dp(24), tTop+2*boxH+dp(12));
    RectF r3 = new RectF(dp(24), tTop+2*(boxH+dp(12)), W-dp(24), tTop+3*boxH+2*dp(12));
    RectF r4 = new RectF(dp(24), tTop+3*(boxH+dp(12)), W-dp(24), tTop+4*boxH+3*dp(12));

    drawToggle(c, r1, getStringRes(R.string.toggle_mandatory), tgMandatory, rules.captureMandatory);
    drawToggle(c, r2, getStringRes(R.string.toggle_max), tgMax, rules.maxCaptureMandatory);
    drawToggle(c, r3, getStringRes(R.string.toggle_turkish_strike), tgTurkishStrike, rules.removeCapturedAtEndOfChain);
    drawToggle(c, r4, getStringRes(R.string.toggle_reduce), tgReduce, rules.reduceMotion);

    // language row
    langRect.set(dp(24), r4.bottom+dp(14), W-dp(24), r4.bottom+dp(14)+dp(72));
    drawPanelOpaque(c, langRect);
    paint.setColor(0xFFFFFFFF);
    paint.setTextAlign(Paint.Align.LEFT);
    paint.setTextSize(dp(20));
    c.drawText(getStringRes(R.string.settings_language)+": "+prefs.getLanguageLabel(getResources()),
        langRect.left+dp(18), langRect.centerY()+dp(7), paint);

    // back button
    float bw = W - dp(96);
    float bh = dp(84);
    btnBack.layout(dp(48), H - bh - dp(28), dp(48)+bw, H - dp(28));
    btnBack.draw(c, sprites.ui(btnBack.spriteName), getStringRes(R.string.menu_back), paint);
  }

  private void drawToggle(Canvas c, RectF rr, String label, UiToggle toggle, boolean on){
    drawPanelOpaque(c, rr);
    paint.setColor(0xFFFFFFFF);
    paint.setTextAlign(Paint.Align.LEFT);
    paint.setTextSize(dp(20));
    c.drawText(label, rr.left+dp(18), rr.centerY()+dp(7), paint);

    toggle.rect.set(rr.right-dp(98), rr.centerY()-dp(22), rr.right-dp(18), rr.centerY()+dp(22));
    toggle.on = on;
    toggle.draw(c, paint);
  }

  private void drawGame(Canvas c, int W, int H){
    // top bar
    RectF top = new RectF(dp(24), dp(22), W-dp(24), dp(128));
    drawPanelOpaque(c, top);
    paint.setColor(0xFFFFFFFF);
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setTextSize(dp(32));
    c.drawText(getStringRes(R.string.app_name), top.centerX(), top.centerY()-dp(6), paint);
    paint.setTextSize(dp(18));
    paint.setColor(0xCCFFFFFF);
    c.drawText(variantLabel(rules.variant), top.centerX(), top.centerY()+dp(28), paint);

    // board area (opaque behind board!)
    float boardTop = top.bottom + dp(18);
    float boardBottom = H - dp(140);
    float sidePad = dp(24);
    float availH = boardBottom - boardTop;
    float availW = W - sidePad*2;

    float boardSize = Math.min(availW, availH);
    float left = (W - boardSize)/2f;
    float topY = boardTop + (availH - boardSize)/2f;

    boardRect.set(left, topY, left+boardSize, topY+boardSize);
    drawPanelOpaque(c, new RectF(boardRect.left-dp(10), boardRect.top-dp(10), boardRect.right+dp(10), boardRect.bottom+dp(10)));

    cell = boardSize / state.n;

    drawBoard(c);
    drawPieces(c);
    drawHints(c);

    // bottom buttons
    float y = H - dp(110);
    float gap = dp(12);
    float btnW = (W - dp(24)*2 - gap*3)/4f;
    float btnH = dp(84);

    btnUndo.layout(dp(24), y, dp(24)+btnW, y+btnH);
    btnReset.layout(dp(24)+btnW+gap, y, dp(24)+2*btnW+gap, y+btnH);
    btnSettings.layout(dp(24)+2*(btnW+gap), y, dp(24)+3*btnW+2*gap, y+btnH);
    btnSound.layout(dp(24)+3*(btnW+gap), y, dp(24)+4*btnW+3*gap, y+btnH);

    btnUndo.draw(c, sprites.ui(btnUndo.spriteName), getStringRes(R.string.btn_undo), paint);
    btnReset.draw(c, sprites.ui(btnReset.spriteName), getStringRes(R.string.btn_reset), paint);
    btnSettings.draw(c, sprites.ui(btnSettings.spriteName), getStringRes(R.string.menu_settings), paint);
    btnSound.spriteName = sfx.isEnabled() ? "btn_sound_on.png" : "btn_sound_off.png";
    btnSound.draw(c, sprites.ui(btnSound.spriteName), getStringRes(R.string.btn_sound), paint);

    // status
    String status;
    if(state.gameOver && state.winner != null){
      status = (state.winner==Color.WHITE) ? getStringRes(R.string.win_white) : getStringRes(R.string.win_black);
    } else {
      status = (state.turn==Color.WHITE) ? getStringRes(R.string.turn_white) : getStringRes(R.string.turn_black);
    }
    paint.setTextAlign(Paint.Align.CENTER);
    paint.setTextSize(dp(18));
    paint.setColor(0xCCFFFFFF);
    c.drawText(status, W/2f, y - dp(14), paint);
  }

  private void drawBoard(Canvas c){
    int n = state.n;
    float r = dp(14);
    // squares
    for(int y=0;y<n;y++){
      for(int x=0;x<n;x++){
        float lx = boardRect.left + x*cell;
        float ty = boardRect.top + y*cell;
        boolean dark = (((x+y)&1)==1);
        if(rules.grid==Rules.MoveGrid.ORTHO){
          // Turkish: use full board; still style chess-like
          dark = (((x+y)&1)==1);
        } else {
          // diagonal variants: still draw all squares, but playable squares highlighted subtly
          dark = (((x+y)&1)==1);
        }

        int col;
        if(dark) col = 0xFF171227;
        else col = 0xFF2A2140;

        paint.setColor(col);
        c.drawRoundRect(new RectF(lx,ty,lx+cell,ty+cell), r, r, paint);
      }
    }

    // border
    paint.setStyle(Paint.Style.STROKE);
    paint.setStrokeWidth(dp(4));
    paint.setColor(0xFFBFA6FF);
    c.drawRoundRect(boardRect, dp(16), dp(16), paint);
    paint.setStyle(Paint.Style.FILL);
  }

  private void drawPieces(Canvas c){
    int n=state.n;
    for(int y=0;y<n;y++){
      for(int x=0;x<n;x++){
        CheckersPiece p = state.board[x][y];
        if(p==null) continue;
        Bitmap bmp = sprites.piece(p.color, p.king);
        if(bmp==null) continue;
        RectF r = cellRect(x,y,0.10f);
        c.drawBitmap(bmp, null, r, paint);
      }
    }

    // selection ring
    if(selX>=0){
      RectF r = cellRect(selX, selY, 0.08f);
      paint.setStyle(Paint.Style.STROKE);
      paint.setStrokeWidth(dp(4));
      paint.setColor(0xFF72E6FF);
      c.drawRoundRect(r, dp(14), dp(14), paint);
      paint.setStyle(Paint.Style.FILL);
    }
  }

  private void drawHints(Canvas c){
    if(selMoves.isEmpty()) return;
    paint.setColor(0xFF72E6FF); // bright and visible, no flashing
    for(Move m: selMoves){
      RectF r = cellRect(m.toX, m.toY, 0.32f);
      c.drawRoundRect(r, dp(18), dp(18), paint);
      paint.setColor(0x66000000);
      c.drawRoundRect(cellRect(m.toX,m.toY,0.40f), dp(18), dp(18), paint);
      paint.setColor(0xFF72E6FF);
    }
  }

  private RectF cellRect(int x,int y, float insetFrac){
    float inset = cell * insetFrac;
    float lx = boardRect.left + x*cell + inset;
    float ty = boardRect.top + y*cell + inset;
    return new RectF(lx, ty, lx+cell-2*inset, ty+cell-2*inset);
  }

  @Override public boolean onTouchEvent(MotionEvent e){
    if(e.getAction()!=MotionEvent.ACTION_DOWN) return true;

    float x=e.getX(), y=e.getY();
    sfx.playTap();

    if(screen==Screen.MENU){
      if(btnPlay.hit(x,y)){
        startGame();
        screen=Screen.GAME;
        return true;
      }
      if(btnSettings.hit(x,y)){
        screen=Screen.SETTINGS;
        return true;
      }
      return true;
    }

    if(screen==Screen.SETTINGS){
      if(btnBack.hit(x,y)){
        // persist settings
        prefs.setVariant(rules.variant);
        prefs.setMandatoryCapture(rules.captureMandatory);
        prefs.setMaxCapture(rules.maxCaptureMandatory);
        prefs.setTurkishStrike(rules.removeCapturedAtEndOfChain);
        prefs.setReduceEffects(rules.reduceMotion);

        // recreate state
        rules = Rules.preset(rules.variant);
        rules.captureMandatory = prefs.getMandatoryCapture();
        rules.maxCaptureMandatory = prefs.getMaxCapture();
        rules.removeCapturedAtEndOfChain = prefs.getTurkishStrike();
        rules.reduceMotion = prefs.getReduceEffects();
        state = new CheckersState(rules);

    tgMandatory.on = rules.captureMandatory;
    tgMax.on = rules.maxCaptureMandatory;
    tgTurkishStrike.on = rules.removeCapturedAtEndOfChain;
    tgReduce.on = rules.reduceMotion;
        undo.clear();
        clearSelection();
        screen=Screen.MENU;
        return true;
      }

      // select variant
      for(UiRow row: variantRows){
        if(row.rect.contains(x,y)){
          rules = Rules.preset(row.variant);
          rules.captureMandatory = tgMandatory.on;
          rules.maxCaptureMandatory = tgMax.on;
          rules.removeCapturedAtEndOfChain = tgTurkishStrike.on;
          rules.reduceMotion = tgReduce.on;
          return true;
        }
      }

      // toggles
      if(tgMandatory.hit(x,y)){ rules.captureMandatory = !rules.captureMandatory; tgMandatory.on=rules.captureMandatory; return true; }
      if(tgMax.hit(x,y)){ rules.maxCaptureMandatory = !rules.maxCaptureMandatory; tgMax.on=rules.maxCaptureMandatory; return true; }
      if(tgTurkishStrike.hit(x,y)){ rules.removeCapturedAtEndOfChain = !rules.removeCapturedAtEndOfChain; tgTurkishStrike.on=rules.removeCapturedAtEndOfChain; return true; }
      if(tgReduce.hit(x,y)){ rules.reduceMotion = !rules.reduceMotion; tgReduce.on=rules.reduceMotion; return true; }

      if(langRect.contains(x,y)){
        prefs.cycleLanguage();
        if(getContext() instanceof MainActivity){
          ((MainActivity)getContext()).recreate();
        }
        return true;
      }

      return true;
    }

    // GAME
    if(btnSettings.hit(x,y)){
      screen=Screen.SETTINGS;
      return true;
    }
    if(btnReset.hit(x,y)){
      startGame();
      return true;
    }
    if(btnUndo.hit(x,y)){
      undoMove();
      return true;
    }
    if(btnSound.hit(x,y)){
      sfx.setEnabled(!sfx.isEnabled());
      return true;
    }

    if(boardRect.contains(x,y)){
      int bx = (int)((x - boardRect.left) / cell);
      int by = (int)((y - boardRect.top) / cell);
      handleBoardTap(bx,by);
      return true;
    }

    return true;
  }

  private void handleBoardTap(int x,int y){
    if(state.gameOver) return;

    // if tapping a destination hint
    if(selX>=0){
      for(Move m: selMoves){
        if(m.toX==x && m.toY==y){
          pushUndo();
          boolean cap = !m.captured.isEmpty();
          if(state.applyMove(m)){
            if(cap) sfx.playCapture(); else sfx.playMove();
            clearSelection();
            if(state.gameOver) sfx.playWin();
          } else {
            sfx.playError();
          }
          return;
        }
      }
    }

    // select piece
    CheckersPiece p = state.pieceAt(x,y);
    if(p!=null && p.color==state.turn){
      selX=x; selY=y;
      selMoves = state.legalMovesFrom(x,y);
      if(selMoves.isEmpty()) sfx.playError();
    } else {
      clearSelection();
      sfx.playError();
    }
  }

  private void clearSelection(){
    selX=-1; selY=-1;
    selMoves = new ArrayList<>();
  }

  private void startGame(){
    rules = Rules.preset(prefs.getVariant());
    rules.captureMandatory = prefs.getMandatoryCapture();
    rules.maxCaptureMandatory = prefs.getMaxCapture();
    rules.removeCapturedAtEndOfChain = prefs.getTurkishStrike();
    rules.reduceMotion = prefs.getReduceEffects();
    state = new CheckersState(rules);

    tgMandatory.on = rules.captureMandatory;
    tgMax.on = rules.maxCaptureMandatory;
    tgTurkishStrike.on = rules.removeCapturedAtEndOfChain;
    tgReduce.on = rules.reduceMotion;
    undo.clear();
    clearSelection();
  }

  private void pushUndo(){
    CheckersPiece[][] b = new CheckersPiece[state.n][state.n];
    for(int yy=0;yy<state.n;yy++){
      for(int xx=0;xx<state.n;xx++){
        CheckersPiece p = state.board[xx][yy];
        b[xx][yy] = (p==null)? null : new CheckersPiece(p.color, p.king);
      }
    }
    undo.push(new Snapshot(b, state.turn));
  }

  private void undoMove(){
    if(undo.isEmpty()){
      sfx.playError();
      return;
    }
    Snapshot s = undo.pop();
    for(int yy=0;yy<state.n;yy++){
      for(int xx=0;xx<state.n;xx++){
        state.board[xx][yy] = s.b[xx][yy];
      }
    }
    state.turn = s.turn;
    state.gameOver=false;
    state.winner=null;
    clearSelection();
    sfx.playTap();
  }

  private float dp(float v){
    return v * getResources().getDisplayMetrics().density;
  }

  private static final class UiButton {
    RectF rect = new RectF();
    String spriteName;
    UiButton(String sprite){ this.spriteName = sprite; }
    void layout(float l,float t,float r,float b){ rect.set(l,t,r,b); }
    boolean hit(float x,float y){ return rect.contains(x,y); }
    void draw(Canvas c, Bitmap sprite, String text, Paint p){
      if(sprite != null) c.drawBitmap(sprite, null, rect, p);
      p.setColor(0xFFFFFFFF);
      p.setTextAlign(Paint.Align.CENTER);
      p.setTextSize(Math.min(rect.height()*0.35f, rect.width()*0.12f));
      c.drawText(text, rect.centerX(), rect.centerY()+p.getTextSize()*0.35f, p);
    }
  }

  private static final class UiToggle {
    RectF rect = new RectF();
    boolean on = false;
    boolean hit(float x,float y){ return rect.contains(x,y); }
    void draw(Canvas c, Paint p){
      float r = rect.height()/2f;
      p.setColor(on ? 0xFF72E6FF : 0xFF3A3254);
      c.drawRoundRect(rect, r, r, p);
      // knob
      float kR = r - 6;
      float cx = on ? rect.right - r : rect.left + r;
      p.setColor(0xFFFFFFFF);
      c.drawCircle(cx, rect.centerY(), kR, p);
    }
  }

  private static final class UiRow {
    final String flagFile;
    final String title;
    final Rules.Variant variant;
    final RectF rect = new RectF();
    UiRow(String flagFile, String title, Rules.Variant v){
      this.flagFile = flagFile; this.title = title; this.variant = v;
    }
  }
}
