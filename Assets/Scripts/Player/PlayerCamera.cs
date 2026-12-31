using UnityEngine;

namespace GoToPrivate.Player
{
    public sealed class PlayerCamera : MonoBehaviour
    {
        [SerializeField] private Vector3 offset = new Vector3(0, 2.8f, -4.5f);
        [SerializeField] private float sensitivity = 2f;
        private float yaw;
        private float pitch = 12f;

        private void LateUpdate()
        {
            yaw += Input.GetAxis("Mouse X") * sensitivity;
            pitch = Mathf.Clamp(pitch - Input.GetAxis("Mouse Y") * sensitivity, -15f, 65f);
            transform.rotation = Quaternion.Euler(pitch, yaw, 0);
            transform.position = transform.parent != null
                ? transform.parent.position + Quaternion.Euler(0, yaw, 0) * offset
                : transform.position;
        }
    }
}