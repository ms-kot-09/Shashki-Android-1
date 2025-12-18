package com.animeboard2d;

import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;

public final class Sfx {
  private final SoundPool sp;
  private final int tap, move, capture, error, win, start;
  private boolean enabled = true;

  public Sfx(Context ctx){
    AudioAttributes at = new AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build();
    sp = new SoundPool.Builder().setMaxStreams(6).setAudioAttributes(at).build();

    tap = sp.load(ctx, R.raw.tap, 1);
    move = sp.load(ctx, R.raw.move, 1);
    capture = sp.load(ctx, R.raw.capture, 1);
    error = sp.load(ctx, R.raw.error, 1);
    win = sp.load(ctx, R.raw.win, 1);
    start = sp.load(ctx, R.raw.start, 1);
  }

  public boolean isEnabled(){ return enabled; }
  public void setEnabled(boolean e){ enabled=e; }

  private void p(int id, float vol){
    if(!enabled) return;
    sp.play(id, vol, vol, 0, 0, 1f);
  }

  public void playTap(){ p(tap, 0.4f); }
  public void playMove(){ p(move, 0.55f); }
  public void playCapture(){ p(capture, 0.6f); }
  public void playError(){ p(error, 0.45f); }
  public void playWin(){ p(win, 0.65f); }
  public void playStart(){ p(start, 0.45f); }

  public void release(){ sp.release(); }
}
