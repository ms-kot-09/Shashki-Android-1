package com.animeboard2d;

import java.util.ArrayList;
import java.util.List;

public final class CheckersState {
  public final Rules rules;
  public final int n;
  public final CheckersPiece[][] board;
  public Color turn;
  public boolean gameOver = false;
  public Color winner = null;

  public CheckersState(Rules rules){
    this.rules = rules;
    this.n = rules.size;
    this.board = new CheckersPiece[n][n];
    reset();
  }

  public void reset(){
    for(int y=0;y<n;y++) for(int x=0;x<n;x++) board[x][y]=null;
    turn = rules.firstTurn;
    gameOver=false; winner=null;

    int rows;
    if(rules.variant==Rules.Variant.THAI) rows = 2;
    else if(rules.size==10) rows = 4;
    else rows = 3;

    // BLACK at top
    for(int y=0;y<rows;y++){
      for(int x=0;x<n;x++){
        if(!rules.playableSquare(x,y)) continue;
        board[x][y] = new CheckersPiece(Color.BLACK,false);
      }
    }
    // WHITE at bottom
    for(int y=n-rows;y<n;y++){
      for(int x=0;x<n;x++){
        if(!rules.playableSquare(x,y)) continue;
        board[x][y] = new CheckersPiece(Color.WHITE,false);
      }
    }

    // THAI: keep 8 per side
    if(rules.variant==Rules.Variant.THAI){
      trimSide(Color.BLACK, 8);
      trimSide(Color.WHITE, 8);
    }
  }

  private void trimSide(Color side, int need){
    int count=0;
    if(side==Color.BLACK){
      for(int y=0;y<n;y++){
        for(int x=0;x<n;x++){
          if(board[x][y]!=null && board[x][y].color==side){
            count++;
            if(count>need) board[x][y]=null;
          }
        }
      }
    } else {
      for(int y=n-1;y>=0;y--){
        for(int x=0;x<n;x++){
          if(board[x][y]!=null && board[x][y].color==side){
            count++;
            if(count>need) board[x][y]=null;
          }
        }
      }
    }
  }

  public boolean inside(int x,int y){ return x>=0 && y>=0 && x<n && y<n; }
  public CheckersPiece pieceAt(int x,int y){ return inside(x,y) ? board[x][y] : null; }

  public boolean reachedBackRank(Color c, int y){
    return (c==Color.WHITE)? (y==0) : (y==n-1);
  }

  public List<Move> legalMoves(){
    List<Move> caps = allCaptures(turn);
    if(rules.captureMandatory && !caps.isEmpty()){
      if(rules.maxCaptureMandatory){
        int mx=0;
        for(Move m: caps) mx=Math.max(mx, m.captureCount());
        List<Move> filtered=new ArrayList<>();
        for(Move m: caps) if(m.captureCount()==mx) filtered.add(m);
        return filtered;
      }
      return caps;
    }
    return allNonCaptures(turn);
  }

  public List<Move> legalMovesFrom(int fx,int fy){
    CheckersPiece p = pieceAt(fx,fy);
    if(p==null || p.color!=turn) return new ArrayList<>();
    List<Move> all = legalMoves();
    List<Move> out=new ArrayList<>();
    for(Move m: all) if(m.fromX==fx && m.fromY==fy) out.add(m);
    return out;
  }

  private List<Move> allNonCaptures(Color side){
    List<Move> out=new ArrayList<>();
    for(int y=0;y<n;y++){
      for(int x=0;x<n;x++){
        CheckersPiece p=board[x][y];
        if(p==null || p.color!=side) continue;
        out.addAll(nonCapturesFrom(x,y,p));
      }
    }
    return out;
  }

  private List<Move> nonCapturesFrom(int x,int y, CheckersPiece p){
    List<Move> out=new ArrayList<>();
    if(rules.grid==Rules.MoveGrid.DIAGONAL){
      int dir = (p.color==Color.WHITE)? -1 : +1;
      if(p.king && rules.kingMove==Rules.KingMove.FLYING){
        for(int dy: new int[]{-1,+1}){
          for(int dx: new int[]{-1,+1}){
            int nx=x+dx, ny=y+dy;
            while(inside(nx,ny) && board[nx][ny]==null){
              out.add(new Move(x,y,nx,ny));
              nx+=dx; ny+=dy;
            }
          }
        }
      } else {
        int[] dyOpts;
        if(p.king) dyOpts = new int[]{-1,+1};
        else dyOpts = new int[]{dir}; // man forward only in all presets here
        for(int dy: dyOpts){
          for(int dx: new int[]{-1,+1}){
            int nx=x+dx, ny=y+dy;
            if(inside(nx,ny) && board[nx][ny]==null) out.add(new Move(x,y,nx,ny));
          }
        }
      }
    } else { // ORTHO (Turkish)
      int dir = (p.color==Color.WHITE)? -1 : +1;
      if(p.king && rules.kingMove==Rules.KingMove.FLYING){
        int[][] vec={{1,0},{-1,0},{0,1},{0,-1}};
        for(int[] v: vec){
          int nx=x+v[0], ny=y+v[1];
          while(inside(nx,ny) && board[nx][ny]==null){
            out.add(new Move(x,y,nx,ny));
            nx+=v[0]; ny+=v[1];
          }
        }
      } else {
        int[][] vec={{0,dir},{1,0},{-1,0}}; // forward or sideways
        for(int[] v: vec){
          int nx=x+v[0], ny=y+v[1];
          if(inside(nx,ny) && board[nx][ny]==null) out.add(new Move(x,y,nx,ny));
        }
      }
    }
    return out;
  }

  private List<Move> allCaptures(Color side){
    List<Move> out=new ArrayList<>();
    for(int y=0;y<n;y++){
      for(int x=0;x<n;x++){
        CheckersPiece p=board[x][y];
        if(p==null || p.color!=side) continue;
        out.addAll(captureSequencesFrom(x,y,p));
      }
    }
    return out;
  }

  private List<Move> captureSequencesFrom(int sx,int sy, CheckersPiece p){
    List<Move> out=new ArrayList<>();
    dfsCapture(sx,sy,sx,sy,p, p.king, new ArrayList<>(), out);
    return out;
  }

  private void dfsCapture(int sx,int sy,int x,int y, CheckersPiece p, boolean asKing, List<int[]> captured, List<Move> out){
    List<int[]> options = singleCaptureOptions(x,y,p,asKing);
    boolean any=false;

    for(int[] opt: options){
      int cx=opt[0], cy=opt[1], nx=opt[2], ny=opt[3];
      CheckersPiece enemy = board[cx][cy];
      if(enemy==null || enemy.color==p.color) continue;

      // apply
      CheckersPiece moving = board[x][y];
      board[x][y]=null;
      board[cx][cy]=null;
      board[nx][ny]=moving;

      List<int[]> cap2 = new ArrayList<>(captured);
      cap2.add(new int[]{cx,cy});

      // promotion during chain
      boolean nextKing = asKing;
      if(!asKing && reachedBackRank(p.color, ny)){
        if(rules.promotionMode==Rules.PromotionMode.IMMEDIATE && rules.continueCaptureAsKingWhenPromoted){
          nextKing = true;
        } else if(rules.promotionMode==Rules.PromotionMode.IMMEDIATE && !rules.continueCaptureAsKingWhenPromoted){
          // stop chain
          out.add(new Move(sx,sy,nx,ny,cap2));
          // revert
          board[nx][ny]=null; board[cx][cy]=enemy; board[x][y]=moving;
          continue;
        } else if(rules.promotionMode==Rules.PromotionMode.NEXT_TURN && rules.continueCaptureAsManWhenReachedBackRank){
          nextKing = false;
        }
      }

      any=true;
      dfsCapture(sx,sy,nx,ny,p,nextKing,cap2,out);

      // revert
      board[nx][ny]=null;
      board[cx][cy]=enemy;
      board[x][y]=moving;
    }

    if(!any && !captured.isEmpty()){
      out.add(new Move(sx,sy,x,y,captured));
    }
  }

  private List<int[]> singleCaptureOptions(int x,int y, CheckersPiece p, boolean asKing){
    List<int[]> out=new ArrayList<>();
    if(rules.grid==Rules.MoveGrid.DIAGONAL){
      int dir = (p.color==Color.WHITE)? -1 : +1;
      int[] dyOpts;
      if(asKing) dyOpts = new int[]{-1,+1};
      else dyOpts = rules.manCapturesBackward ? new int[]{-1,+1} : new int[]{dir};

      if(asKing && rules.kingCapturesFlying){
        for(int dy: new int[]{-1,+1}){
          for(int dx: new int[]{-1,+1}){
            int nx=x+dx, ny=y+dy;
            boolean seen=false;
            int ex=-1,ey=-1;
            while(inside(nx,ny)){
              if(board[nx][ny]==null){
                if(seen){
                  if(!rules.thaiKingMustLandImmediatelyBehindCaptured || (nx==ex+dx && ny==ey+dy)){
                    out.add(new int[]{ex,ey,nx,ny});
                  }
                }
              } else {
                if(board[nx][ny].color==p.color) break;
                if(seen) break;
                seen=true; ex=nx; ey=ny;
              }
              nx+=dx; ny+=dy;
            }
          }
        }
      } else {
        for(int dy: dyOpts){
          for(int dx: new int[]{-1,+1}){
            int cx=x+dx, cy=y+dy;
            int nx=x+dx*2, ny=y+dy*2;
            if(inside(nx,ny) && board[nx][ny]==null && inside(cx,cy) && board[cx][cy]!=null && board[cx][cy].color!=p.color){
              out.add(new int[]{cx,cy,nx,ny});
            }
          }
        }
      }
    } else {
      int dir = (p.color==Color.WHITE)? -1 : +1;
      int[][] vecMen={{0,dir},{1,0},{-1,0},{0,-dir}};
      int[][] vecKing={{1,0},{-1,0},{0,1},{0,-1}};
      int[][] vec = asKing ? vecKing : vecMen;

      if(asKing && rules.kingCapturesFlying){
        for(int[] v: vec){
          int nx=x+v[0], ny=y+v[1];
          boolean seen=false; int ex=-1,ey=-1;
          while(inside(nx,ny)){
            if(board[nx][ny]==null){
              if(seen) out.add(new int[]{ex,ey,nx,ny});
            } else {
              if(board[nx][ny].color==p.color) break;
              if(seen) break;
              seen=true; ex=nx; ey=ny;
            }
            nx+=v[0]; ny+=v[1];
          }
        }
      } else {
        for(int[] v: vec){
          int cx=x+v[0], cy=y+v[1];
          int nx=x+v[0]*2, ny=y+v[1]*2;
          if(inside(nx,ny) && board[nx][ny]==null && inside(cx,cy) && board[cx][cy]!=null && board[cx][cy].color!=p.color){
            out.add(new int[]{cx,cy,nx,ny});
          }
        }
      }
    }
    return out;
  }

  public boolean applyMove(Move m){
    if(gameOver) return false;

    Move chosen=null;
    for(Move lm: legalMoves()){
      if(lm.fromX==m.fromX && lm.fromY==m.fromY && lm.toX==m.toX && lm.toY==m.toY){
        chosen=lm; break;
      }
    }
    if(chosen==null) return false;

    CheckersPiece p=board[chosen.fromX][chosen.fromY];
    board[chosen.fromX][chosen.fromY]=null;
    board[chosen.toX][chosen.toY]=p;

    for(int[] c: chosen.captured) board[c[0]][c[1]]=null;

    // promotion
    if(!p.king && reachedBackRank(p.color, chosen.toY)){
      if(rules.promotionMode==Rules.PromotionMode.STOP_AND_PROMOTE){
        p.king=true; // already stop; we don't allow same-turn extra (handled in DFS)
      } else if(rules.promotionMode==Rules.PromotionMode.NEXT_TURN){
        p.king=true;
      } else {
        p.king=true;
      }
    }

    // win check: opponent has no pieces or no moves
    Color opp = turn.opposite();
    if(countPieces(opp)==0 || legalMovesFor(opp).isEmpty()){
      gameOver=true;
      winner=turn;
      return true;
    }

    turn = opp;
    return true;
  }

  private int countPieces(Color side){
    int c=0;
    for(int y=0;y<n;y++) for(int x=0;x<n;x++){
      CheckersPiece p=board[x][y];
      if(p!=null && p.color==side) c++;
    }
    return c;
  }

  private List<Move> legalMovesFor(Color side){
    Color save=turn;
    turn=side;
    List<Move> ms=legalMoves();
    turn=save;
    return ms;
  }
}
