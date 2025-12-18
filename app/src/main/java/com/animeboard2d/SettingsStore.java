package com.animeboard2d;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;

public final class SettingsStore {
  private static final String PREF = "shashki_settings";
  private static final String K_VARIANT = "variant";
  private static final String K_MANDATORY = "mandatory";
  private static final String K_MAX = "maxcap";
  private static final String K_TURK = "turkstrike";
  private static final String K_REDUCE = "reduce";
  private static final String K_LANG = "lang"; // system/ru/uk/en

  private final SharedPreferences sp;

  public SettingsStore(Context ctx){
    sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE);
  }

  public Rules.Variant getVariant(){
    String v = sp.getString(K_VARIANT, Rules.Variant.RUSSIAN.name());
    try { return Rules.Variant.valueOf(v); } catch (Exception e){ return Rules.Variant.RUSSIAN; }
  }
  public void setVariant(Rules.Variant v){ sp.edit().putString(K_VARIANT, v.name()).apply(); }

  public boolean getMandatoryCapture(){ return sp.getBoolean(K_MANDATORY, true); }
  public void setMandatoryCapture(boolean v){ sp.edit().putBoolean(K_MANDATORY, v).apply(); }

  public boolean getMaxCapture(){ return sp.getBoolean(K_MAX, false); }
  public void setMaxCapture(boolean v){ sp.edit().putBoolean(K_MAX, v).apply(); }

  public boolean getTurkishStrike(){ return sp.getBoolean(K_TURK, false); }
  public void setTurkishStrike(boolean v){ sp.edit().putBoolean(K_TURK, v).apply(); }

  public boolean getReduceEffects(){ return sp.getBoolean(K_REDUCE, true); }
  public void setReduceEffects(boolean v){ sp.edit().putBoolean(K_REDUCE, v).apply(); }

  public String getLanguage(){ return sp.getString(K_LANG, "system"); }
  public void setLanguage(String lang){ sp.edit().putString(K_LANG, lang).apply(); }

  public void cycleLanguage(){
    String cur = getLanguage();
    String next;
    switch (cur){
      case "ru": next="uk"; break;
      case "uk": next="en"; break;
      case "en": next="system"; break;
      case "system":
      default: next="ru"; break;
    }
    setLanguage(next);
  }

  public String getLanguageLabel(Resources r){
    String cur = getLanguage();
    switch (cur){
      case "ru": return r.getString(R.string.lang_ru);
      case "uk": return r.getString(R.string.lang_uk);
      case "en": return r.getString(R.string.lang_en);
      case "system":
      default: return r.getString(R.string.lang_system);
    }
  }
}
