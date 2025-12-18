package com.animeboard2d;

public class Rules {
  public enum MoveGrid { DIAGONAL, ORTHO }
  public enum KingMove { STEP, FLYING, FLYING_STEP_CAPTURE }
  public enum PromotionMode { IMMEDIATE, NEXT_TURN, STOP_AND_PROMOTE }
  public enum Variant { RUSSIAN, INTERNATIONAL, ENGLISH, THAI, TURKISH }

  public Variant variant = Variant.RUSSIAN;

  public int size = 8;
  public MoveGrid grid = MoveGrid.DIAGONAL;
  public boolean darkSquaresOnly = true;

  public int menPerSide = 12;
  public Color firstTurn = Color.WHITE;

  public boolean manMovesForwardOnly = true;
  public boolean manCapturesBackward = true;

  public KingMove kingMove = KingMove.FLYING;
  public boolean kingCapturesFlying = true;
  public boolean thaiKingMustLandImmediatelyBehindCaptured = false;

  public boolean captureMandatory = true;
  public boolean maxCaptureMandatory = false;
  public boolean removeCapturedAtEndOfChain = false;

  public PromotionMode promotionMode = PromotionMode.IMMEDIATE;
  public boolean continueCaptureAsKingWhenPromoted = true;
  public boolean continueCaptureAsManWhenReachedBackRank = false;

  public boolean reduceMotion = true;

  public static Rules preset(Variant v){
    Rules r = new Rules();
    r.variant = v;
    switch (v){
      case RUSSIAN:
        r.size=8; r.grid=MoveGrid.DIAGONAL; r.darkSquaresOnly=true;
        r.menPerSide=12; r.firstTurn=Color.WHITE;
        r.manMovesForwardOnly=true; r.manCapturesBackward=true;
        r.kingMove=KingMove.FLYING; r.kingCapturesFlying=true;
        r.captureMandatory=true; r.maxCaptureMandatory=false;
        r.removeCapturedAtEndOfChain=false;
        r.promotionMode=PromotionMode.IMMEDIATE;
        r.continueCaptureAsKingWhenPromoted=true;
        r.continueCaptureAsManWhenReachedBackRank=false;
        r.reduceMotion=true;
        break;

      case INTERNATIONAL:
        r.size=10; r.grid=MoveGrid.DIAGONAL; r.darkSquaresOnly=true;
        r.menPerSide=20; r.firstTurn=Color.WHITE;
        r.manMovesForwardOnly=true; r.manCapturesBackward=false;
        r.kingMove=KingMove.FLYING; r.kingCapturesFlying=true;
        r.captureMandatory=true; r.maxCaptureMandatory=true;
        r.removeCapturedAtEndOfChain=false;
        r.promotionMode=PromotionMode.NEXT_TURN;
        r.continueCaptureAsKingWhenPromoted=false;
        r.continueCaptureAsManWhenReachedBackRank=true;
        r.reduceMotion=true;
        break;

      case ENGLISH:
        r.size=8; r.grid=MoveGrid.DIAGONAL; r.darkSquaresOnly=true;
        r.menPerSide=12; r.firstTurn=Color.WHITE;
        r.manMovesForwardOnly=true; r.manCapturesBackward=false;
        r.kingMove=KingMove.FLYING_STEP_CAPTURE;
        r.kingCapturesFlying=false;
        r.captureMandatory=true; r.maxCaptureMandatory=false;
        r.removeCapturedAtEndOfChain=false;
        r.promotionMode=PromotionMode.STOP_AND_PROMOTE;
        r.continueCaptureAsKingWhenPromoted=false;
        r.continueCaptureAsManWhenReachedBackRank=false;
        r.reduceMotion=true;
        break;

      case THAI:
        r.size=8; r.grid=MoveGrid.DIAGONAL; r.darkSquaresOnly=true;
        r.menPerSide=8; r.firstTurn=Color.BLACK;
        r.manMovesForwardOnly=true; r.manCapturesBackward=false;
        r.kingMove=KingMove.FLYING; r.kingCapturesFlying=true;
        r.captureMandatory=true; r.maxCaptureMandatory=false;
        r.removeCapturedAtEndOfChain=false;
        r.thaiKingMustLandImmediatelyBehindCaptured=true;
        r.promotionMode=PromotionMode.IMMEDIATE;
        r.continueCaptureAsKingWhenPromoted=true;
        r.reduceMotion=true;
        break;

      case TURKISH:
        r.size=8; r.grid=MoveGrid.ORTHO; r.darkSquaresOnly=false;
        r.menPerSide=16; r.firstTurn=Color.WHITE;
        r.manMovesForwardOnly=true; r.manCapturesBackward=true;
        r.kingMove=KingMove.FLYING; r.kingCapturesFlying=true;
        r.captureMandatory=true; r.maxCaptureMandatory=true;
        r.removeCapturedAtEndOfChain=true;
        r.promotionMode=PromotionMode.IMMEDIATE;
        r.continueCaptureAsKingWhenPromoted=true;
        r.reduceMotion=true;
        break;
    }
    return r;
  }

  public boolean playableSquare(int x,int y){
    if(!darkSquaresOnly) return true;
    return ((x + y) & 1) == 1;
  }
}
