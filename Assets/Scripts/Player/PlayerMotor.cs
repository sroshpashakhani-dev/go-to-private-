using UnityEngine;
namespace GoToPrivate.Player {
 [RequireComponent(typeof(CharacterController))]
 public sealed class PlayerMotor : MonoBehaviour {
  [SerializeField] private float moveSpeed=5f, gravity=-18f, jumpHeight=1.2f;
  private CharacterController controller; private Vector3 verticalVelocity;
  private void Awake(){controller=GetComponent<CharacterController>();}
  private void Update(){
   float x=Input.GetAxisRaw("Horizontal"), z=Input.GetAxisRaw("Vertical");
   if(Mathf.Abs(MobileInput.MoveX)+Mathf.Abs(MobileInput.MoveY)>.01f){x=MobileInput.MoveX;z=MobileInput.MoveY;}
   Vector3 move=transform.right*x+transform.forward*z;
   controller.Move(move.normalized*moveSpeed*Time.deltaTime);
   if(controller.isGrounded&&verticalVelocity.y<0)verticalVelocity.y=-2f;
   if(controller.isGrounded&&(Input.GetButtonDown("Jump")||MobileInput.ConsumeJump()))verticalVelocity.y=Mathf.Sqrt(jumpHeight*-2f*gravity);
   verticalVelocity.y+=gravity*Time.deltaTime;controller.Move(verticalVelocity*Time.deltaTime);
  }
 }
}