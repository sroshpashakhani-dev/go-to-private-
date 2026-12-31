using UnityEngine;
using GoToPrivate.InventorySystem;
using GoToPrivate.World;

namespace GoToPrivate.Player
{
    [RequireComponent(typeof(Inventory))]
    public sealed class PlayerInteractor : MonoBehaviour
    {
        [SerializeField] private float reach = 3.2f;
        [SerializeField] private float repeatDelay = .25f;
        private Inventory inventory;
        private Camera viewCamera;
        private float nextUse;

        private void Awake()
        {
            inventory = GetComponent<Inventory>();
            viewCamera = GetComponentInChildren<Camera>();
        }

        private void Update()
        {
            bool pressed = Input.GetKeyDown(KeyCode.E) || MobileInput.ConsumeGather();
            if (!pressed || Time.time < nextUse || viewCamera == null) return;
            nextUse = Time.time + repeatDelay;
            if (Physics.Raycast(viewCamera.transform.position, viewCamera.transform.forward, out RaycastHit hit, reach))
            {
                ResourceNode node = hit.collider.GetComponentInParent<ResourceNode>();
                if (node != null) node.Harvest(transform, inventory);
            }
        }
    }
}