package com.animeboard2d;

import android.app.Activity;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;

public final class MainActivity extends Activity {
  private SettingsStore prefs;

  @Override protected void attachBaseContext(android.content.Context newBase){
    prefs = new SettingsStore(newBase);
    super.attachBaseContext(LocaleUtil.wrap(newBase, prefs.getLanguage()));
  }

  @Override protected void onCreate(Bundle savedInstanceState){
    super.onCreate(savedInstanceState);
    hideSystemUI();
    setContentView(new GameView(this));
  }

  @Override public void onWindowFocusChanged(boolean hasFocus){
    super.onWindowFocusChanged(hasFocus);
    if(hasFocus) hideSystemUI();
  }

  private void hideSystemUI(){
    View decor = getWindow().getDecorView();
    WindowInsetsController c = decor.getWindowInsetsController();
    if(c != null){
      c.hide(WindowInsets.Type.statusBars() | WindowInsets.Type.navigationBars());
      c.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
    }
  }
}
