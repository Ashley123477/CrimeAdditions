package com.ashley.crimeadditions.machine.api;
/** Item routing roles; insertion modes accept water. FE input is independent on every face. */
public enum SideMode {
    DISABLED(false,false,0xFF4E5652,"Disabled"), INPUT(true,false,0xFF428CCC,"Input"),
    OUTPUT(false,true,0xFFCE813E,"Output"), BOTH(true,true,0xFF6BA750,"Input/output"),
    EXTRA(true,false,0xFFB77ACB,"Extra");
    public static final int SYNC_BITS=3;
    public final boolean input,output;public final int color;public final String label;
    SideMode(boolean i,boolean o,int color,String label){input=i;output=o;this.color=color;this.label=label;}
    public SideMode previous(){return switch(this){case DISABLED->BOTH;case INPUT->DISABLED;case EXTRA->INPUT;case OUTPUT->EXTRA;case BOTH->OUTPUT;};}
    public SideMode next(){return switch(this){case DISABLED->INPUT;case INPUT->EXTRA;case EXTRA->OUTPUT;case OUTPUT->BOTH;case BOTH->DISABLED;};}
    public static SideMode unpack(int packed,MachineFace face){int index=(packed>>(face.ordinal()*SYNC_BITS))&7;return index<values().length?values()[index]:DISABLED;}
}

