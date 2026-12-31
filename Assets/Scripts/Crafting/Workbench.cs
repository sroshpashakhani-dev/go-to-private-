using UnityEngine;
using GoToPrivate.InventorySystem;

namespace GoToPrivate.Crafting
{
    public sealed class Workbench : MonoBehaviour
    {
        [Range(1, 3)] [SerializeField] private int tier = 1;
        public int Tier => tier;

        public bool Upgrade(Inventory inventory)
        {
            if (tier >= 3 || inventory == null) return false;
            int wood = tier * 25;
            int stone = tier * 20;
            int metal = tier * 10;
            if (!inventory.Has(ResourceType.Wood, wood) ||
                !inventory.Has(ResourceType.Stone, stone) ||
                !inventory.Has(ResourceType.Metal, metal)) return false;

            inventory.Spend(ResourceType.Wood, wood);
            inventory.Spend(ResourceType.Stone, stone);
            inventory.Spend(ResourceType.Metal, metal);
            tier++;
            return true;
        }
    }
}