package com.animeboard2d;

import android.content.res.AssetManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

public final class SpriteStore {
  private final AssetManager am;
  private final Map<String, Bitmap> cache = new HashMap<>();

  public SpriteStore(AssetManager am){ this.am=am; }

  private Bitmap load(String path){
    if(cache.containsKey(path)) return cache.get(path);
    try(InputStream is = am.open(path)){
      Bitmap b = BitmapFactory.decodeStream(is);
      cache.put(path, b);
      return b;
    } catch (IOException e){
      cache.put(path, null);
      return null;
    }
  }

  public Bitmap bg(){
    return load("sprites/bg/bg_01.png");
  }

  public Bitmap piece(Color c, boolean king){
    String name = king ? (c==Color.WHITE ? "king_white.png" : "king_black.png")
                       : (c==Color.WHITE ? "man_white.png" : "man_black.png");
    return load("sprites/pieces/" + name);
  }

  public Bitmap ui(String file){
    return load("sprites/ui/" + file);
  }

  public Bitmap flag(String file){
    return load("sprites/flags/" + file);
  }
}
