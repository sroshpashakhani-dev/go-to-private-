using System;
using System.Collections.Generic;
using UnityEngine;

namespace GoToPrivate.InventorySystem
{
    public enum ResourceType { Wood, Stone, Metal, Components, Ammo, Medkit }

    [Serializable]
    public sealed class Inventory : MonoBehaviour
    {
        [SerializeField] private int capacity = 500;
        private readonly Dictionary<ResourceType, int> items = new Dictionary<ResourceType, int>();

        public int Count(ResourceType type) => items.TryGetValue(type, out int value) ? value : 0;
        public event Action<ResourceType, int> Changed;

        public bool Add(ResourceType type, int amount)
        {
            if (amount <= 0 || TotalItems() + amount > capacity) return false;
            items[type] = Count(type) + amount;
            Changed?.Invoke(type, items[type]);
            return true;
        }

        public bool Has(ResourceType type, int amount) => Count(type) >= amount;

        public bool Spend(ResourceType type, int amount)
        {
            if (amount <= 0 || !Has(type, amount)) return false;
            items[type] = Count(type) - amount;
            Changed?.Invoke(type, items[type]);
            return true;
        }

        private int TotalItems()
        {
            int total = 0;
            foreach (var pair in items) total += pair.Value;
            return total;
        }
    }
}