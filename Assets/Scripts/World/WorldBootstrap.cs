using UnityEngine;
using GoToPrivate.Player;
using GoToPrivate.UI;
using GoToPrivate.InventorySystem;
using GoToPrivate.Survival;
using GoToPrivate.Multiplayer;

namespace GoToPrivate.World
{
    public sealed class WorldBootstrap : MonoBehaviour
    {
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        private static void EnsureWorld()
        {
            if (FindObjectOfType<WorldBootstrap>() == null)
                new GameObject("GTP World").AddComponent<WorldBootstrap>();
        }

        private void Start()
        {
            if (GameObject.Find("Prototype Ground") == null)
            {
                var ground = GameObject.CreatePrimitive(PrimitiveType.Plane);
                ground.name = "Prototype Ground";
                ground.transform.localScale = new Vector3(12, 1, 12);
                ground.GetComponent<Renderer>().material.color = new Color(.19f, .31f, .18f);
            }

            if (GameObject.Find("Player") == null)
            {
                var player = new GameObject("Player");
                player.transform.position = new Vector3(0, 1, 0);
                var controller = player.AddComponent<CharacterController>();
                controller.height = 1.8f;
                controller.radius = .35f;
                controller.center = new Vector3(0, .9f, 0);
                player.AddComponent<PlayerMotor>();
                player.AddComponent<MobileInput>();
                player.AddComponent<Inventory>();
                player.AddComponent<SurvivalStats>();
                player.AddComponent<PlayerInteractor>();

                var cameraObject = new GameObject("Main Camera");
                cameraObject.tag = "MainCamera";
                cameraObject.transform.SetParent(player.transform, false);
                cameraObject.transform.localPosition = new Vector3(0, 1.62f, 0);
                cameraObject.AddComponent<Camera>();
                cameraObject.AddComponent<AudioListener>();
                cameraObject.AddComponent<PlayerCamera>();
            }

            var sun = FindObjectOfType<Light>();
            if (sun == null)
            {
                var go = new GameObject("Sun");
                sun = go.AddComponent<Light>();
                sun.type = LightType.Directional;
                sun.intensity = 1.15f;
                sun.transform.rotation = Quaternion.Euler(50, -30, 0);
            }

            if (FindObjectOfType<DayNightCycle>() == null) gameObject.AddComponent<DayNightCycle>();
            if (FindObjectOfType<SurvivalHUD>() == null) gameObject.AddComponent<SurvivalHUD>();
            if (FindObjectOfType<LocalHotspotMultiplayer>() == null) gameObject.AddComponent<LocalHotspotMultiplayer>();

            for (int i = 0; i < 18; i++)
            {
                float angle = i * 2.399f;
                float radius = Random.Range(9f, 38f);
                Vector3 position = new Vector3(Mathf.Cos(angle) * radius, 1.2f, Mathf.Sin(angle) * radius);
                var trunk = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
                trunk.name = "Tree Resource";
                trunk.transform.position = position;
                trunk.transform.localScale = new Vector3(.45f, 1.2f, .45f);
                trunk.GetComponent<Renderer>().material.color = new Color(.24f, .16f, .08f);
                var crown = GameObject.CreatePrimitive(PrimitiveType.Sphere);
                crown.name = "Tree Canopy";
                crown.transform.position = position + Vector3.up * 2.3f;
                crown.transform.localScale = Vector3.one * 2.2f;
                crown.GetComponent<Renderer>().material.color = new Color(.12f, .28f, .12f);
                var node = trunk.AddComponent<ResourceNode>();
                node.Configure(ResourceType.Wood, 5);
            }

            CreateResource(PrimitiveType.Cube, "Stone Deposit", new Vector3(5, .55f, 4), new Color(.38f, .4f, .42f), ResourceType.Stone, 8);
            CreateResource(PrimitiveType.Cube, "Metal Deposit", new Vector3(-6, .55f, 8), new Color(.22f, .3f, .36f), ResourceType.Metal, 4);
        }

        private static void CreateResource(PrimitiveType shape, string label, Vector3 position, Color color, ResourceType type, int amount)
        {
            var nodeObject = GameObject.CreatePrimitive(shape);
            nodeObject.name = label;
            nodeObject.transform.position = position;
            nodeObject.transform.localScale = Vector3.one * 1.1f;
            nodeObject.GetComponent<Renderer>().material.color = color;
            nodeObject.AddComponent<ResourceNode>().Configure(type, amount);
        }
    }
}