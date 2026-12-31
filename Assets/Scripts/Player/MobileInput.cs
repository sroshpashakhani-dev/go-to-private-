using UnityEngine;
namespace GoToPrivate.Player {
 public sealed class MobileInput : MonoBehaviour {
  public static float MoveX { get; private set; }
  public static float MoveY { get; private set; }
  public static bool JumpPressed { get; private set; }
  public static bool GatherPressed { get; private set; }
  private bool left,right,forward,backward;
  private void Update() {
   MoveX=(right?1f:0f)-(left?1f:0f);
   MoveY=(forward?1f:0f)-(backward?1f:0f);
  }
  private void OnGUI() {
   const int s=76; int pad=18; int y=Screen.height-s-pad;
   GUI.Box(new Rect(pad,y-s-pad,s*3,s*2+pad),"");
   left=GUI.RepeatButton(new Rect(pad+s,y,s,s),"◀");
   right=GUI.RepeatButton(new Rect(pad+s*2,y,s,s),"▶");
   forward=GUI.RepeatButton(new Rect(pad+s,y-s,s,s),"▲");
   backward=GUI.RepeatButton(new Rect(pad+s,y+s,s,s),"▼");
   if(GUI.Button(new Rect(Screen.width-s-pad,Screen.height-s-pad,s,s),"JUMP")) JumpPressed=true;
   if(GUI.Button(new Rect(Screen.width-s-pad,Screen.height-s*2-pad*2,s,s),"GATHER")) GatherPressed=true;
  }
  public static bool ConsumeJump(){bool v=JumpPressed;JumpPressed=false;return v;}
  public static bool ConsumeGather(){bool v=GatherPressed;GatherPressed=false;return v;}
 }
}