package com.ashley.crimeadditions.machine.api;
import net.minecraft.core.Direction;
/** Saved ordering is part of schema v1. Faces are relative to horizontal block facing. */
public enum MachineFace {
    FRONT("Front"), BACK("Back"), LEFT("Left"), RIGHT("Right"), TOP("Top"), BOTTOM("Bottom");
    public final String label;MachineFace(String label){this.label=label;}
    // Left/right are viewed by a player looking at the machine's front.
    public Direction direction(Direction facing){return switch(this){case FRONT->facing;case BACK->facing.getOpposite();case LEFT->facing.getClockWise();case RIGHT->facing.getCounterClockWise();case TOP->Direction.UP;case BOTTOM->Direction.DOWN;};}
    public static MachineFace relative(Direction direction,Direction facing){for(var face:values())if(face.direction(facing)==direction)return face;throw new IllegalArgumentException("Non-horizontal machine facing");}
}
