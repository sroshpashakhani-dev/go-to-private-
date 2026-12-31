using UnityEngine;
using GoToPrivate.Save;
using GoToPrivate.Survival;
namespace GoToPrivate.UI {
 public sealed class SurvivalHUD : MonoBehaviour {
  private SurvivalStats stats; private SaveData data; private float saveTimer;
  private void Start(){stats=FindObjectOfType<SurvivalStats>();data=SaveSystem.Load();}
  private void Update(){saveTimer+=Time.deltaTime;if(saveTimer>15f){saveTimer=0;SaveNow();}}
  private void OnGUI(){GUI.color=Color.white;GUI.Box(new Rect(12,12,210,92),"GO TO PRIVATE");if(stats){GUI.Label(new Rect(24,42,190,22),"SURVIVAL  |  STAY ALIVE");GUI.Label(new Rect(24,64,190,22),"HP "+Mathf.RoundToInt(stats.Health));}GUI.Label(new Rect(12,Screen.height-32,320,24),"Prototype build • Explore and gather");}
  private void SaveNow(){if(stats!=null){data.health=stats.Health;SaveSystem.Save(data);}}
  private void OnApplicationPause(bool pause){if(pause)SaveNow();}
  private void OnApplicationQuit(){SaveNow();}
 }
}