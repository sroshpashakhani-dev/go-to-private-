using UnityEngine;
namespace GoToPrivate.Player {
 public sealed class CameraFollow : MonoBehaviour {
  [SerializeField] private Transform target; [SerializeField] private Vector3 offset=new Vector3(0,4,-6); [SerializeField] private float smooth=8f;
  private void LateUpdate(){if(!target){var p=GameObject.Find("Player");if(p)target=p.transform;}if(!target)return;
   Vector3 desired=target.position+target.TransformDirection(offset);transform.position=Vector3.Lerp(transform.position,desired,smooth*Time.deltaTime);transform.LookAt(target.position+Vector3.up*1.2f);
  }
 }
}