package com.ashley.questcompat;

import com.ashley.ceconomy.trades.LegacyTradeItem;
import com.google.gson.*;
import dev.ftb.mods.ftblibrary.snbt.SNBT;
import dev.ftb.mods.ftblibrary.snbt.SNBTCompoundTag;
import dev.ftb.mods.ftbfiltersystem.api.FTBFilterSystemAPI;
import dev.ftb.mods.ftbquests.quest.*;
import dev.ftb.mods.ftbquests.quest.task.*;
import dev.ftb.mods.ftbquests.quest.reward.*;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import java.nio.file.*;
import java.util.*;

/** Offline-copy migration, run only from an isolated verification server. Not in release jar. */
public final class QuestMigration {
    private static final class ContentUnavailable extends IllegalArgumentException {ContentUnavailable(String message){super(message);}}
    private final Map<String,String> mappings=new HashMap<>();
    private final Map<String,String> itemMappings=new HashMap<>();
    private final List<String> changes=new ArrayList<>(), retired=new ArrayList<>(), issues=new ArrayList<>();
    private final HolderLookup.Provider registry;
    private int before,after;
    private record ChapterFile(Path path,SNBTCompoundTag tag) {}
    private final Map<String,CompoundTag> removed=new LinkedHashMap<>();
    public QuestMigration(HolderLookup.Provider registry,Path workspace,Path successorJar)throws Exception {
        this.registry=registry;
        try(var stream=Files.list(workspace.resolve("src/main/resources/migrations"))) {
            for(var file:stream.filter(p->p.toString().endsWith(".json")).sorted().toList()) {
                var root=JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                if(root.has("rules"))for(var value:root.getAsJsonArray("rules")) {
                    var r=value.getAsJsonObject();
                    if(r.has("from")&&r.has("to"))mappings.put(r.get("from").getAsString(),r.get("to").getAsString());
                }
            }
        }
        var approved=JsonParser.parseString(Files.readString(workspace.resolve("src/main/resources/approved_inventory_successors.json"))).getAsJsonObject();
        approved.entrySet().forEach(e->mappings.put(e.getKey(),e.getValue().getAsString()));
        defaults();
        // Read our existing, tested item successors without loading BlockMigrator as a mod.
        // This is a verification tool only; no migrator code or dependency enters the release.
        try(var loader=new java.net.URLClassLoader(new java.net.URL[]{successorJar.toRealPath().toUri().toURL()},getClass().getClassLoader())) {
            var cls=Class.forName("com.ashley.blockmigrator.migration.compat.ApprovedItemMigration",true,loader);
            var field=cls.getDeclaredField("RENAMES");field.setAccessible(true);
            ((Map<?,?>)field.get(null)).forEach((k,v)->itemMappings.put(k.toString(),v.toString()));
        }
    }
    public QuestMigration(HolderLookup.Provider registry,Map<String,String> blocks,Map<String,String> items) {
        this.registry=registry;mappings.putAll(blocks);defaults();itemMappings.putAll(items);
    }
    private void defaults() {
        mappings.put("calemieconomy:wallet","ceconomy:wallet");
        itemMappings.put("mekanism:upgrade_gas","mekanism:upgrade_chemical");
        mappings.put("thermal:corn","culturaldelights:corn_cob");mappings.put("thermal:eggplant","culturaldelights:eggplant");
        for(String n:List.of("onion","rice","tomato"))mappings.put("thermal:"+n,"farmersdelight:"+n);
        mappings.put("thermal:tomato_seeds","farmersdelight:tomato_seeds");
        mappings.put("thermal:rice_seeds","farmersdelight:rice");
        mappings.put("thermal:corn_seeds","culturaldelights:corn_kernels");
        mappings.put("thermal:eggplant_seeds","culturaldelights:eggplant_seeds");
        mappings.put("thermal:strawberry","neapolitan:strawberries");
        mappings.put("thermal:flax","supplementaries:flax");mappings.put("thermal:flax_seeds","supplementaries:flax_seeds");
    }

    private String replacement(String id,boolean block) {
        String target=block?mappings.getOrDefault(id,id):itemMappings.getOrDefault(id,mappings.getOrDefault(id,id));
        if(target.equals(id) && id.startsWith("calemieconomy:"))target="ceconomy:"+id.substring(id.indexOf(':')+1);
        if(target.equals(id) && id.startsWith("ceconomynextgen:"))target="ceconomy:"+id.substring(id.indexOf(':')+1);
        if(target.equals(id) && id.startsWith("ashleyscrimeadditions:"))target="crimeadditions:"+id.substring(id.indexOf(':')+1);
        var parsed=ResourceLocation.tryParse(target);
        if(parsed==null||target.equals("minecraft:air"))return null;
        boolean found=block?BuiltInRegistries.BLOCK.containsKey(parsed):BuiltInRegistries.ITEM.containsKey(parsed);
        if(!found)return null;
        if(!id.equals(target))changes.add(id+" -> "+target);
        return target;
    }
    private static String modernTag(String id) {
        if(id.equals("forge:stripped_wood"))return "c:stripped_woods";
        if(id.equals("forge:stripped_logs"))return "c:stripped_logs";
        if(id.equals("forge:tools/hoes"))return "minecraft:hoes";
        if(id.startsWith("alcocraft:"))return "alcocraftplus:"+id.substring(10);
        return id.startsWith("forge:")?"c:"+id.substring(6):id;
    }
    private Tag item(Tag raw)throws Exception {
        return item(raw,0);
    }
    private Tag item(Tag raw,int depth)throws Exception {
        if(depth>16)throw new IllegalArgumentException("Nested quest filter exceeds 16 levels");
        String original;
        CompoundTag tag;
        if(raw instanceof StringTag s) {original=s.getAsString();tag=new CompoundTag();tag.putString("id",original);tag.putInt("count",1);}
        else if(raw instanceof CompoundTag c) { tag=c.copy();original=c.getString("id"); }
        else throw new IllegalArgumentException("Unsupported item value "+raw);
        if(original.equals("itemfilters:tag")) {
            String name=modernTag(tag.getCompound("tag").getString("value"));
            var key=TagKey.create(Registries.ITEM,ResourceLocation.parse(name));
            if(BuiltInRegistries.ITEM.getTag(key).isEmpty() || BuiltInRegistries.ITEM.getTag(key).get().size()==0)
                throw new ContentUnavailable("Empty replacement item tag: "+name);
            return FTBFilterSystemAPI.api().makeTagFilter(key).save(registry);
        }
        if(original.equals("itemfilters:or")){
            var members=new ListTag();for(Tag member:tag.getCompound("tag").getList("items",Tag.TAG_COMPOUND))try{members.add(item(member,depth+1));}catch(ContentUnavailable e){issues.add("Removed obsolete OR-filter alternative: "+e.getMessage());}
            if(members.isEmpty())throw new ContentUnavailable("Every OR-filter alternative was removed");
            var filter=new ItemStack(AddonBlocks.LEGACY_FILTER.get());var value=new CompoundTag();value.put("any",members);filter.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.of(value));return filter.save(registry);
        }
        String id=replacement(original,false);
        if(id==null)throw new ContentUnavailable("Removed/unavailable item "+original);
        tag.putString("id",id);
        if(tag.contains("tag") || tag.contains("Count")) {
            int amount=Math.max(1,tag.getInt("Count"));
            var legacy=tag.getCompound("tag").copy();var components=new CompoundTag();
            normalizeLegacyText(legacy);
            if(id.equals("ceconomy:wallet") && legacy.contains("Currency")){var currency=legacy.getCompound("Currency");if(!currency.contains("Amount",Tag.TAG_ANY_NUMERIC))throw new IllegalArgumentException("Invalid legacy wallet currency");components.putLong("ceconomy:wallet_currency",currency.getLong("Amount"));legacy.remove("Currency");}
            if(id.equals("hostilenetworks:prediction") && legacy.contains("data_model")){var model=legacy.getCompound("data_model");if(!model.getAllKeys().equals(Set.of("id")))throw new IllegalArgumentException("Unsupported prediction data fields");components.putString("hostilenetworks:data_model",model.getString("id"));legacy.remove("data_model");}
            if(legacy.contains("Drug")){if(!legacy.contains("Drug",Tag.TAG_STRING))throw new IllegalArgumentException("Invalid drugged food data");String drug=legacy.getString("Drug");components.put("minecraft:custom_data",new CompoundTag());components.getCompound("minecraft:custom_data").putString("Drug",drug);legacy.remove("Drug");}
            tag.put("tag",legacy);CompoundTag converted=LegacyTradeItem.convert(id,tag,0);converted.putInt("count",amount);converted.getCompound("components").merge(components);if(!converted.contains("components"))converted.put("components",components);tag=converted;
        }
        if(!tag.contains("count"))tag.putInt("count",1);
        var decoded=ItemStack.CODEC.parse(registry.createSerializationContext(NbtOps.INSTANCE),tag).getOrThrow();
        if(decoded.isEmpty())throw new IllegalArgumentException("Empty item "+original);
        if(decoded.getOrDefault(net.minecraft.core.component.DataComponents.CUSTOM_DATA,net.minecraft.world.item.component.CustomData.EMPTY).copyTag().contains("Drug")){
            var contents=Class.forName("com.tm.calemicrime.item.drug.DruggedContents");var result=(com.mojang.serialization.DataResult<?>)contents.getMethod("read",ItemStack.class).invoke(null,decoded);var drug=((Optional<?>)result.getOrThrow()).orElseThrow();contents.getMethod("set",ItemStack.class,contents).invoke(null,decoded,drug);
        }
        return decoded.save(registry);
    }
    private static void normalizeLegacyText(CompoundTag legacy){
        var display=legacy.getCompound("display");if(display.contains("Name"))display.putString("Name",normalizeJson(display.getString("Name")));
        if(display.contains("Lore")){var lines=new ListTag();for(Tag line:display.getList("Lore",Tag.TAG_STRING))lines.add(StringTag.valueOf(normalizeJson(line.getAsString())));display.put("Lore",lines);}
        if(legacy.contains("pages")){var pages=new ListTag();for(Tag page:legacy.getList("pages",Tag.TAG_STRING))pages.add(StringTag.valueOf(normalizeJson(page.getAsString())));legacy.put("pages",pages);}
    }
    private static String normalizeJson(String text){try{var json=JsonParser.parseString(text);normalizeJsonNode(json);return json.toString();}catch(JsonParseException e){return text;}}
    private static void normalizeJsonNode(JsonElement node){if(node.isJsonArray())node.getAsJsonArray().forEach(QuestMigration::normalizeJsonNode);else if(node.isJsonObject()){var object=node.getAsJsonObject();if(object.has("color") && object.get("color").isJsonPrimitive() && object.get("color").getAsString().equals("reset")){object.addProperty("color","white");for(String style:List.of("bold","italic","underlined","strikethrough","obfuscated"))if(!object.has(style))object.addProperty(style,false);}if(object.has("color") && object.get("color").isJsonPrimitive() && object.get("color").getAsString().equals("dark_dark_grey"))object.addProperty("color","#333333");object.entrySet().forEach(e->normalizeJsonNode(e.getValue()));}}
    private void object(CompoundTag n,boolean task)throws Exception {
        String type=n.getString("type");
        if(n.contains("item"))n.put("item",item(n.get("item")));
        if(n.contains("icon")) {
            try {n.put("icon",item(n.get("icon")));}catch(Exception e){n.remove("icon");issues.add("Removed unavailable decorative icon: "+e.getMessage());}
        }
        if(task) {
            String effective=type.isEmpty()?"ftbquests:item":type.contains(":")?type:"ftbquests:"+type;
            if(!TaskTypes.TYPES.containsKey(ResourceLocation.parse(effective)))throw new IllegalArgumentException("Unregistered task "+type);
            if(n.contains("block")) {
                String block=n.getString("block");String target;
                if(n.getInt("block_type")==1 || block.startsWith("#")){String name=modernTag(block.startsWith("#")?block.substring(1):block);var key=TagKey.create(Registries.BLOCK,ResourceLocation.parse(name));if(BuiltInRegistries.BLOCK.getTag(key).isEmpty() || BuiltInRegistries.BLOCK.getTag(key).get().size()==0)throw new ContentUnavailable("Empty replacement block tag: "+name);target=(block.startsWith("#")?"#":"")+name;}else target=replacement(block,true);
                if(target==null)throw new ContentUnavailable("Removed/unavailable block "+block);
                n.putString("block",target);
            }
            if(n.contains("replaced")){String original=n.getString("replaced");if(!original.equals("minecraft:air")){String target=replacement(original,true);if(target==null)throw new ContentUnavailable("Removed replacement-block requirement "+original);n.putString("replaced",target);}}
            if(type.equals("location") || type.equals("ftbquests:location")) {
                if(n.contains("x")&&!n.contains("position"))n.putIntArray("position",new int[]{n.getInt("x"),n.getInt("y"),n.getInt("z")});
                if(!n.contains("size"))n.putIntArray("size",new int[]{Math.max(1,n.getInt("w")),Math.max(1,n.getInt("h")),Math.max(1,n.getInt("d"))});
            }
        } else {
            String effective=type.isEmpty()?"ftbquests:item":type.contains(":")?type:"ftbquests:"+type;
            if(!RewardTypes.TYPES.containsKey(ResourceLocation.parse(effective)))throw new IllegalArgumentException("Unregistered reward "+type);
            if(type.equals("command")) {
                String command=n.getString("command");
                if(command.matches("/?crime team(?: .*|$)"))throw new ContentUnavailable("Obsolete crime-team reward command");
                var tokens=java.util.regex.Pattern.compile("(?<![a-z0-9_./:-])([a-z0-9_.-]+:[a-z0-9_./-]+)(?![a-z0-9_./:-])").matcher(command);var rewritten=new StringBuffer();
                while(tokens.find()){String original=tokens.group(1);String target=original;if(mappings.containsKey(original) || itemMappings.containsKey(original) || original.startsWith("calemieconomy:") || original.startsWith("ceconomynextgen:") || original.startsWith("ashleyscrimeadditions:")){target=replacement(original,false);if(target==null)throw new ContentUnavailable("Command references removed item "+original);}tokens.appendReplacement(rewritten,java.util.regex.Matcher.quoteReplacement(target));}tokens.appendTail(rewritten);command=rewritten.toString();
                n.putString("command",command);
            }
            for(String key:List.of("rewards"))if(n.contains(key))for(Tag r:n.getList(key,Tag.TAG_COMPOUND))object((CompoundTag)r,false);
        }
    }
    public void migrate(Path old,Path output,Path templates)throws Exception {
        Files.createDirectories(output.resolve("config/ftbquests/quests/chapters"));
        List<ChapterFile> chapters=new ArrayList<>();
        try(var paths=Files.list(old.resolve("quests/chapters"))) {
            for(Path p:paths.filter(p->p.toString().endsWith(".snbt")).sorted().toList()) {
                var root=Objects.requireNonNull(SNBT.read(p),"Unreadable "+p);
                ListTag remaining=new ListTag();
                for(Tag raw:root.getList("quests",Tag.TAG_COMPOUND)) {
                    var original=((CompoundTag)raw).copy();var q=((CompoundTag)raw).copy();before++;
                    try {
                        // Missing icons are decorative and never justify retiring a functioning quest.
                        if(q.contains("icon"))try{q.put("icon",item(q.get("icon")));}catch(Exception e){q.remove("icon");}
                        for(Tag t:q.getList("tasks",Tag.TAG_COMPOUND))object((CompoundTag)t,true);
                        ListTag rewards=new ListTag();
                        for(Tag r:q.getList("rewards",Tag.TAG_COMPOUND)) {
                            try{object((CompoundTag)r,false);rewards.add(r);}catch(ContentUnavailable e){issues.add("Removed reward "+q.getString("id")+": "+e.getMessage());}
                        }
                        q.put("rewards",rewards);
                        if(q.getBoolean("secret"))q.putBoolean("invisible",true);
                        if(q.getBoolean("repeatable"))q.putBoolean("can_repeat",true);
                        remaining.add(q);after++;
                    } catch(Exception e) {
                        if(!(e instanceof ContentUnavailable))throw new IllegalStateException("Converter gap in quest "+original.getString("id")+"; refusing to retire it",e);
                        removed.put(original.getString("id"),original);
                        retired.add(p.getFileName()+"\t"+original.getString("id")+"\t"+original.getString("title")+"\t"+e.getMessage());
                    }
                }
                root.put("quests",remaining);
                if(root.contains("icon"))try{root.put("icon",item(root.get("icon")));}catch(Exception e){root.remove("icon");}
                chapters.add(new ChapterFile(p,root));
            }
        }
        for(var chapter:chapters) {
            for(Tag raw:chapter.tag.getList("quests",Tag.TAG_COMPOUND)) {
                var q=(CompoundTag)raw;var deps=new LinkedHashSet<String>();
                for(Tag dep:q.getList("dependencies",Tag.TAG_STRING))expand(dep.getAsString(),deps,new HashSet<>());
                var list=new ListTag();deps.forEach(s->list.add(StringTag.valueOf(s)));q.put("dependencies",list);
            }
            SNBT.write(output.resolve("config/ftbquests/quests/chapters").resolve(chapter.path.getFileName()),chapter.tag);
        }
        var data=Objects.requireNonNull(SNBT.read(old.resolve("quests/data.snbt")));
        if(data.contains("icon"))try{data.put("icon",item(data.get("icon")));}catch(Exception e){data.remove("icon");}
        ListTag emergency=new ListTag();for(Tag i:data.getList("emergency_items",Tag.TAG_COMPOUND))try{emergency.add(item(i));}catch(Exception e){issues.add(e.getMessage());}
        data.put("emergency_items",emergency);
        SNBT.write(output.resolve("config/ftbquests/quests/data.snbt"),data);
        for(String name:List.of("chapter_groups.snbt"))Files.copy(old.resolve("quests").resolve(name),output.resolve("config/ftbquests/quests").resolve(name),StandardCopyOption.REPLACE_EXISTING);
        Files.createDirectories(output.resolve("config/ftbquests/quests/reward_tables"));
        try(var paths=Files.list(old.resolve("quests/reward_tables"))) {
            for(Path p:paths.filter(p->p.toString().endsWith(".snbt")).toList()) {
                var table=Objects.requireNonNull(SNBT.read(p));var rewards=new ListTag();
                for(Tag r:table.getList("rewards",Tag.TAG_COMPOUND))try{object((CompoundTag)r,false);rewards.add(r);}catch(ContentUnavailable e){issues.add("Removed table reward "+p.getFileName()+": "+e.getMessage());}
                table.put("rewards",rewards);SNBT.write(output.resolve("config/ftbquests/quests/reward_tables").resolve(p.getFileName()),table);
            }
        }
        Files.createDirectories(output.resolve("quests_structures"));
        try(var paths=Files.list(templates)){for(Path p:paths.filter(p->p.toString().endsWith(".nbt")).toList()){
            var template=NbtIo.readCompressed(p,NbtAccounter.create(1024*1024));template=net.minecraft.util.datafix.DataFixTypes.STRUCTURE.updateToCurrentVersion(net.minecraft.util.datafix.DataFixers.getDataFixer(),template,template.contains("DataVersion")?template.getInt("DataVersion"):2975);
            List<ListTag> palettes=new ArrayList<>();if(template.contains("palette"))palettes.add(template.getList("palette",Tag.TAG_COMPOUND));for(Tag palette:template.getList("palettes",Tag.TAG_LIST))palettes.add((ListTag)palette);
            for(var palette:palettes)for(Tag raw:palette){var state=(CompoundTag)raw;String original=state.getString("Name"),target=replacement(original,true);if(target==null)throw new IllegalStateException("Template "+p.getFileName()+" requires unavailable block "+original);state.putString("Name",target);issues.add("Template "+p.getFileName()+": "+original+" -> "+target);}
            for(Tag cell:template.getList("blocks",Tag.TAG_COMPOUND)){var block=(CompoundTag)cell;if(block.contains("nbt"))block.put("nbt",templateItems(block.getCompound("nbt"),0,p.getFileName().toString()));}
            StructureModel.decode(template,registry);NbtIo.writeCompressed(template,output.resolve("quests_structures").resolve(p.getFileName()));
        }}
        var archive=new SNBTCompoundTag();var list=new ListTag();removed.values().forEach(list::add);archive.put("retired_quests",list);SNBT.write(output.resolve("retired-quests.snbt"),archive);
        Files.write(output.resolve("retired-quests.tsv"),retired);
        Files.write(output.resolve("migration-notes.txt"),issues);
        Files.write(output.resolve("replacements.txt"),new TreeSet<>(changes));
        Files.writeString(output.resolve("counts.txt"),"Before: "+before+"\nAfter: "+after+"\nRetired: "+removed.size()+"\n");
    }
    private Tag templateItems(Tag raw,int depth,String template)throws Exception {
        if(depth>32)throw new IllegalArgumentException("Excessively nested template data");
        if(raw instanceof CompoundTag n){
            if(n.contains("id",Tag.TAG_STRING) && (n.contains("Count",Tag.TAG_ANY_NUMERIC) || n.contains("count",Tag.TAG_ANY_NUMERIC))){
                int amount=n.contains("Count")?n.getInt("Count"):n.getInt("count");if(amount<=0 || n.getString("id").equals("minecraft:air")){issues.add("Template "+template+": removed empty item entry");return null;}
                // Slot belongs to the container entry, not the item-stack codec.
                var stack=n.copy();stack.remove("Slot");
                try{var converted=(CompoundTag)item(stack);if(n.contains("Slot"))converted.put("Slot",n.get("Slot").copy());return converted;}catch(ContentUnavailable e){issues.add("Template "+template+": "+e.getMessage());return null;}
            }
            var out=n.copy();for(String key:n.getAllKeys()){var value=templateItems(n.get(key),depth+1,template);if(value==null)out.remove(key);else out.put(key,value);}return out;
        }
        if(raw instanceof ListTag list){var out=new ListTag();for(Tag member:list){var value=templateItems(member,depth+1,template);if(value!=null)out.add(value);}return out;}return raw.copy();
    }
    private void expand(String id,Set<String> target,Set<String> seen) {
        if(!seen.add(id))throw new IllegalArgumentException("Dependency cycle through retired quest "+id);
        if(!removed.containsKey(id))target.add(id);
        else for(Tag dep:removed.get(id).getList("dependencies",Tag.TAG_STRING))expand(dep.getAsString(),target,new HashSet<>(seen));
    }
}
