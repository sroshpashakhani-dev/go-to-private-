using UnityEngine;
namespace GoToPrivate.World {
 public sealed class DayNightCycle : MonoBehaviour {
  [SerializeField] private Light sun; [SerializeField] private float fullDaySeconds=360f;
  [Range(0,1)][SerializeField] private float timeOfDay=.28f;
  private void Update(){timeOfDay=(timeOfDay+Time.deltaTime/fullDaySeconds)%1f;float angle=timeOfDay*360f-90f;
   if(sun){sun.transform.rotation=Quaternion.Euler(angle,35f,0);float intensity=Mathf.Clamp01(Mathf.Sin(timeOfDay*Mathf.PI*2f)*1.4f);sun.intensity=intensity;RenderSettings.ambientIntensity=Mathf.Lerp(.18f,1f,intensity);}
  }
 }
}