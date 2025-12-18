package com.animeboard2d;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Configuration;

import java.util.Locale;

public final class LocaleUtil {
  private LocaleUtil(){}

  public static Context wrap(Context base, String lang){
    if(lang == null || lang.equals("system")) return base;
    Locale locale = Locale.forLanguageTag(lang);
    Locale.setDefault(locale);

    Configuration config = new Configuration(base.getResources().getConfiguration());
    config.setLocale(locale);
    config.setLayoutDirection(locale);

    return new ContextWrapper(base.createConfigurationContext(config));
  }

  public static void applyLanguage(Context ctx, String lang){
    // No-op here; activity recreate will apply via attachBaseContext.
  }
}
