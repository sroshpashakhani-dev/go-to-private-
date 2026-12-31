using UnityEngine;
using GoToPrivate.Player;
using GoToPrivate.UI;
namespace GoToPrivate.World {
 public sealed class WorldBootstrap : MonoBehaviour {
  [RuntimeInitializeOnLoadMethod(RuntimeInitializeLoadType.AfterSceneLoad)]
  private static void EnsureWorld(){if(FindObjectOfType<WorldBootstrap>()==null)new GameObject("GTP World").AddComponent<WorldBootstrap>();}
  private void Start(){
   if(GameObject.Find("Prototype Ground")==null){var ground=GameObject.CreatePrimitive(PrimitiveType.Plane);ground.name="Prototype Ground";ground.transform.localScale=new Vector3(12,1,12);ground.GetComponent<Renderer>().material.color=new Color(.19f,.31f,.18f);}
   if(GameObject.Find("Player")==null){var p=GameObject.CreatePrimitive(PrimitiveType.Capsule);p.name="Player";p.transform.position=new Vector3(0,1,0);p.AddComponent<CharacterController>();p.AddComponent<PlayerMotor>();p.AddComponent<MobileInput>();}
   if(Camera.main==null){var c=new GameObject("Main Camera").AddComponent<Camera>();c.tag="MainCamera";c.transform.position=new Vector3(0,5,-8);c.transform.LookAt(Vector3.up);}
   var sun=FindObjectOfType<Light>();if(!sun){var go=new GameObject("Sun");sun=go.AddComponent<Light>();sun.type=LightType.Directional;sun.transform.rotation=Quaternion.Euler(50,-30,0);}
   if(!FindObjectOfType<DayNightCycle>())gameObject.AddComponent<DayNightCycle>();
   if(!FindObjectOfType<SurvivalHUD>())gameObject.AddComponent<SurvivalHUD>();
   for(int i=0;i<12;i++){var tree=GameObject.CreatePrimitive(PrimitiveType.Cylinder);tree.name="Tree Resource";tree.transform.position=new Vector3(Random.Range(-35,35),1.4f,Random.Range(-35,35));tree.transform.localScale=new Vector3(.55f,1.4f,.55f);tree.GetComponent<Renderer>().material.color=new Color(.24f,.16f,.08f);}
  }
 }
}