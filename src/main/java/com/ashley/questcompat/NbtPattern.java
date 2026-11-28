package com.ashley.questcompat;
import net.minecraft.nbt.*;
/** Compound subset matching with explicit unordered-list or prefix-list semantics. */
public final class NbtPattern {
    private NbtPattern(){}
    public static boolean matches(Tag required,Tag actual,boolean positional){
        if(required==null)return true;if(actual==null || required.getId()!=actual.getId())return false;
        if(required instanceof CompoundTag a && actual instanceof CompoundTag b){for(String k:a.getAllKeys())if(!matches(a.get(k),b.get(k),positional))return false;return true;}
        if(required instanceof ListTag a && actual instanceof ListTag b){if(a.size()>b.size())return false;for(int i=0;i<a.size();i++){if(positional){if(!matches(a.get(i),b.get(i),true))return false;}else{boolean found=false;for(Tag tag:b)if(matches(a.get(i),tag,false)){found=true;break;}if(!found)return false;}}return true;}
        return required.equals(actual);
    }
    public static CompoundTag parse(String text){try{return text.isBlank()?new CompoundTag():TagParser.parseTag(text);}catch(Exception e){return null;}}
}
