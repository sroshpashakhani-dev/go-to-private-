using UnityEngine;
using GoToPrivate.InventorySystem;

namespace GoToPrivate.World
{
    public sealed class ResourceNode : MonoBehaviour
    {
        [SerializeField] private ResourceType resourceType = ResourceType.Wood;
        [SerializeField] private int amount = 5;
        [SerializeField] private float interactionDistance = 3f;
        private bool depleted;

        public bool Harvest(Transform player, Inventory inventory)
        {
            if (depleted || player == null || inventory == null) return false;
            if (Vector3.Distance(player.position, transform.position) > interactionDistance) return false;
            if (!inventory.Add(resourceType, amount)) return false;
            depleted = true;
            gameObject.SetActive(false);
            return true;
        }
    }
}