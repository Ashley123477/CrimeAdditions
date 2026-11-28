// Standalone, deterministic acid resources; also invoked by the main resource generator.
const fs = require('fs');
const path = require('path');
const root = path.resolve(__dirname, '../src/main/resources');
const write = (file, data) => {
  const dest = path.join(root, file);
  fs.mkdirSync(path.dirname(dest), {recursive: true});
  fs.writeFileSync(dest, JSON.stringify(data, null, 2) + '\n');
};
const name = 'hydrochloric_acid';
const id = 'crimeadditions:' + name;
write(`assets/crimeadditions/blockstates/${name}.json`, {variants: {'': {model: `crimeadditions:block/${name}`}}});
write(`assets/crimeadditions/models/block/${name}.json`, {textures: {particle: 'minecraft:block/water_still', still: 'minecraft:block/water_still', flow: 'minecraft:block/water_flow'}});
write(`assets/crimeadditions/models/item/${name}_bucket.json`, {parent: 'neoforge:item/bucket', loader: 'neoforge:fluid_container', fluid: id});
for (const namespace of ['c', 'crimeadditions']) {
  write(`data/${namespace}/tags/fluid/${name}.json`, {replace: false, values: [id, 'crimeadditions:flowing_' + name]});
}
write(`data/c/tags/item/buckets/${name}.json`, {replace: false, values: [id + '_bucket']});
const buckets = JSON.parse(fs.readFileSync(path.join(root, 'data/c/tags/item/buckets.json'), 'utf8'));
if (!buckets.values.includes(id + '_bucket')) buckets.values.push(id + '_bucket');
write('data/c/tags/item/buckets.json', buckets);
const langPath = 'assets/crimeadditions/lang/en_us.json';
const lang = JSON.parse(fs.readFileSync(path.join(root, langPath), 'utf8'));
for (const type of ['fluid', 'block', 'chemical']) lang[`${type}.crimeadditions.${name}`] = 'Hydrochloric Acid';
lang[`item.crimeadditions.${name}_bucket`] = 'Hydrochloric Acid Bucket';
write(langPath, lang);
write(`data/crimeadditions/recipe/compat/mekanism/rotary_${name}.json`, {
  'neoforge:conditions': [{type: 'neoforge:mod_loaded', modid: 'mekanism'}],
  type: 'mekanism:rotary',
  chemical_input: {amount: 1, chemical: id}, chemical_output: {amount: 1, id},
  fluid_input: {amount: 1, tag: 'c:' + name}, fluid_output: {amount: 1, id}
});
