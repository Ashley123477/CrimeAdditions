// Compatibility entry point: money now uses the item-folder artwork in every view.
// Do not regenerate the retired textures/item/gui folder.
const fs = require('fs');
const path = require('path');
function applyMoneyModels() {
  const dest = path.resolve(__dirname, '../src/main/resources/assets/crimeadditions/models/item');
  for (const name of ['wet_bill', 'dry_unpressed_bill', 'pressed_bill', 'counterfeit_money']) {
    const model = {parent: 'minecraft:item/generated', textures: {layer0: `crimeadditions:item/${name}`}};
    fs.writeFileSync(path.join(dest, `${name}.json`), JSON.stringify(model, null, 2) + '\n');
  }
  console.log('Applied direct item-folder money texture mappings.');
}
module.exports = applyMoneyModels;
if (require.main === module) applyMoneyModels();
