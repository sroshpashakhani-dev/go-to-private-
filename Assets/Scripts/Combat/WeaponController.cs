using System.Collections;
using UnityEngine;

namespace GoToPrivate.Combat {
    public sealed class WeaponController : MonoBehaviour {
        [SerializeField] private WeaponDefinition weapon;
        [SerializeField] private Camera aimCamera;
        [SerializeField] private LayerMask hitMask = ~0;
        [SerializeField] private ParticleSystem muzzleFlash;
        [SerializeField] private AudioSource shotAudio;
        private int ammo;
        private float nextShotTime;
        private bool reloading;

        public int AmmoInMagazine => ammo;
        public int MagazineSize => weapon != null ? weapon.magazineSize : 0;
        public bool IsReloading => reloading;

        private void Awake() {
            if (aimCamera == null) aimCamera = Camera.main;
            if (weapon != null) ammo = weapon.magazineSize;
        }

        private void Update() {
            if (weapon == null || reloading) return;
            bool wantsFire = weapon.automatic ? Input.GetButton("Fire1") : Input.GetButtonDown("Fire1");
            if (wantsFire && Time.time >= nextShotTime) {
                if (ammo > 0) Fire();
                else StartCoroutine(Reload());
            }
            if (Input.GetKeyDown(KeyCode.R) && ammo < weapon.magazineSize)
                StartCoroutine(Reload());
        }

        private void Fire() {
            if (aimCamera == null) return;
            ammo--;
            nextShotTime = Time.time + 1f / weapon.shotsPerSecond;
            if (muzzleFlash != null) muzzleFlash.Play();
            if (shotAudio != null) shotAudio.Play();

            Ray ray = aimCamera.ViewportPointToRay(new Vector3(.5f, .5f, 0f));
            if (Physics.Raycast(ray, out RaycastHit hit, weapon.range, hitMask, QueryTriggerInteraction.Ignore)) {
                IDamageable target = hit.collider.GetComponentInParent<IDamageable>();
                if (target != null) target.TakeDamage(weapon.damage);
            }
        }

        private IEnumerator Reload() {
            if (reloading || weapon == null || ammo == weapon.magazineSize) yield break;
            reloading = true;
            yield return new WaitForSeconds(weapon.reloadSeconds);
            ammo = weapon.magazineSize;
            reloading = false;
        }
    }
}
