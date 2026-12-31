using System.IO;
using UnityEngine;
namespace GoToPrivate.Save {
 [System.Serializable] public class SaveData { public float health=100, hunger=100, thirst=100; public int wood,stone,metal; }
 public static class SaveSystem {
  private static string PathName=>Path.Combine(Application.persistentDataPath,"g2p_save.json");
  public static void Save(SaveData data){File.WriteAllText(PathName,JsonUtility.ToJson(data,true));}
  public static SaveData Load(){if(!File.Exists(PathName))return new SaveData();try{return JsonUtility.FromJson<SaveData>(File.ReadAllText(PathName))??new SaveData();}catch{return new SaveData();}}
 }
}