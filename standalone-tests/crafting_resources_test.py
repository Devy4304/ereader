import json
import unittest
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1] / "src" / "main" / "resources"


def load(path):
    return json.loads((ROOT / path).read_text(encoding="utf-8"))


class CraftingResourcesTest(unittest.TestCase):
    def test_recipes_and_unlocks(self):
        for item, unlock_item in (("battery", "minecraft:redstone"), ("ereader", "ereader:battery")):
            with self.subTest(item=item):
                recipe = load(f"data/ereader/recipe/{item}.json")
                self.assertEqual("minecraft:crafting_shaped", recipe["type"])
                self.assertEqual(f"ereader:{item}", recipe["result"]["id"])
                pattern = recipe["pattern"]
                self.assertTrue(1 <= len(pattern) <= 3)
                self.assertTrue(1 <= len(pattern[0]) <= 3)
                self.assertTrue(all(len(row) == len(pattern[0]) for row in pattern))
                self.assertEqual(set("".join(pattern)) - {" "}, set(recipe["key"]))
                advancement = load(f"data/ereader/advancement/recipes/{'misc' if item == 'battery' else 'equipment'}/{item}.json")
                self.assertEqual([f"ereader:{item}"], advancement["rewards"]["recipes"])
                criteria = advancement["criteria"]
                inventory = next(value for value in criteria.values() if value["trigger"] == "minecraft:inventory_changed")
                self.assertEqual(unlock_item, inventory["conditions"]["items"][0]["items"])
                self.assertEqual(set(criteria), set(advancement["requirements"][0]))
        self.assertIn("ereader:battery", load("data/ereader/recipe/ereader.json")["key"].values())

    def test_item_models_and_names(self):
        names = load("assets/ereader/lang/en_us.json")
        for item in ("battery", "ereader"):
            with self.subTest(item=item):
                self.assertTrue(names[f"item.ereader.{item}"])
                self.assertTrue(load(f"assets/ereader/items/{item}.json")["model"])
                self.assertTrue(load(f"assets/ereader/models/item/{item}.json"))


if __name__ == "__main__":
    unittest.main()