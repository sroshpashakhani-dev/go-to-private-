using UnityEngine;
using GoToPrivate.Player;
using GoToPrivate.InventorySystem;
using GoToPrivate.Survival;

namespace GoToPrivate.World
{
    public static class GameBootstrap
    {
        [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
        private static void Initialize()
        {
            if (Object.FindObjectOfType<PlayerMotor>() != null) return;

            RenderSettings.ambientLight = new Color(0.55f, 0.58f, 0.62f);
            var ground = GameObject.CreatePrimitive(PrimitiveType.Plane);
            ground.name = "Wilderness Ground";
            ground.transform.localScale = new Vector3(20, 1, 20);
            ground.GetComponent<Renderer>().material.color = new Color(0.20f, 0.29f, 0.18f);

            var lightObject = new GameObject("Sun");
            var light = lightObject.AddComponent<Light>();
            light.type = LightType.Directional;
            light.intensity = 1.15f;
            lightObject.transform.rotation = Quaternion.Euler(48, -32, 0);

            var player = new GameObject("Player");
            player.transform.position = new Vector3(0, 1.1f, -4);
            player.AddComponent<CharacterController>();
            player.AddComponent<PlayerMotor>();
            player.AddComponent<Inventory>();
            player.AddComponent<SurvivalStats>();
            player.AddComponent<PlayerCamera>();

            var cameraObject = new GameObject("Main Camera");
            cameraObject.tag = "MainCamera";
            cameraObject.transform.position = player.transform.position + new Vector3(0, 2.5f, -4);
            cameraObject.transform.rotation = Quaternion.Euler(12, 0, 0);
            cameraObject.AddComponent<Camera>();
            cameraObject.AddComponent<AudioListener>();

            CreateResource(PrimitiveType.Cylinder, "Wood Node", new Vector3(3, 1, 1), new Color(0.35f, 0.19f, 0.08f), InventorySystem.ResourceType.Wood);
            CreateResource(PrimitiveType.Cube, "Stone Node", new Vector3(-3, 0.6f, 2), Color.gray, InventorySystem.ResourceType.Stone);
            CreateResource(PrimitiveType.Cube, "Metal Node", new Vector3(2, 0.5f, 5), new Color(0.25f, 0.3f, 0.36f), InventorySystem.ResourceType.Metal);

            for (int i = 0; i < 24; i++)
            {
                float x = Mathf.Sin(i * 2.4f) * Random.Range(8f, 17f);
                float z = Mathf.Cos(i * 1.7f) * Random.Range(8f, 17f);
                var trunk = GameObject.CreatePrimitive(PrimitiveType.Cylinder);
                trunk.name = "Tree Trunk";
                trunk.transform.position = new Vector3(x, 1.2f, z);
                trunk.transform.localScale = new Vector3(0.45f, 1.2f, 0.45f);
                trunk.GetComponent<Renderer>().material.color = new Color(0.25f, 0.13f, 0.06f);
                var crown = GameObject.CreatePrimitive(PrimitiveType.Sphere);
                crown.name = "Tree Crown";
                crown.transform.position = new Vector3(x, 3f, z);
                crown.transform.localScale = Vector3.one * 2.3f;
                crown.GetComponent<Renderer>().material.color = new Color(0.12f, 0.28f, 0.12f);
            }
        }

        private static void CreateResource(PrimitiveType shape, string label, Vector3 position, Color color, InventorySystem.ResourceType type)
        {
            var node = GameObject.CreatePrimitive(shape);
            node.name = label;
            node.transform.position = position;
            node.GetComponent<Renderer>().material.color = color;
            var harvest = node.AddComponent<ResourceNode>();
            harvest.Configure(type, 5);
        }
    }
}