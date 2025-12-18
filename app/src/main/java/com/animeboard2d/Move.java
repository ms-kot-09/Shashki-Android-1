package com.animeboard2d;

import java.util.ArrayList;
import java.util.List;

public final class Move {
  public final int fromX, fromY, toX, toY;
  public final List<int[]> captured; // list of {x,y}
  public Move(int fx,int fy,int tx,int ty){
    this.fromX=fx; this.fromY=fy; this.toX=tx; this.toY=ty;
    this.captured=new ArrayList<>();
  }
  public Move(int fx,int fy,int tx,int ty, List<int[]> cap){
    this.fromX=fx; this.fromY=fy; this.toX=tx; this.toY=ty;
    this.captured=new ArrayList<>(cap);
  }
  public int captureCount(){ return captured.size(); }
}
