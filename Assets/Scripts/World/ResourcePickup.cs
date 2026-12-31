using UnityEngine;
using GoToPrivate.Player;
namespace GoToPrivate.World {
 public sealed class ResourcePickup : MonoBehaviour {
  [SerializeField] private int amount=1; private bool taken;
  private void Update(){if(taken||!MobileInput.ConsumeGather())return;var p=GameObject.Find("Player");if(p&&Vector3.Distance(p.transform.position,transform.position)<3f){taken=true;gameObject.SetActive(false);Debug.Log("Gathered "+amount+" wood");}}
 }
}