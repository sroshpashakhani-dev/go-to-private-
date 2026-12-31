using UnityEngine;

namespace GoToPrivate.Combat {
    [CreateAssetMenu(menuName = "GO TO PRIVATE/Weapon Definition", fileName = "WeaponDefinition")]
    public sealed class WeaponDefinition : ScriptableObject {
        [Header("Identity")]
        public string weaponName = "Starter Rifle";
        [Min(1)] public int damage = 24;
        [Min(1f)] public float range = 120f;
        [Min(0.05f)] public float shotsPerSecond = 5f;
        [Min(1)] public int magazineSize = 30;
        [Min(0f)] public float reloadSeconds = 1.8f;
        public bool automatic = true;
    }
}
