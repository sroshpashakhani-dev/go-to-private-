using UnityEngine;

namespace GoToPrivate.Player
{
    public sealed class PlayerCamera : MonoBehaviour
    {
        [SerializeField] private float sensitivity = 2.2f;
        [SerializeField] private float minimumPitch = -80f;
        [SerializeField] private float maximumPitch = 80f;
        private float pitch;

        private void LateUpdate()
        {
            float yawInput = Input.GetAxis("Mouse X") * sensitivity;
            float pitchInput = Input.GetAxis("Mouse Y") * sensitivity;
            if (transform.parent != null)
                transform.parent.Rotate(Vector3.up, yawInput, Space.World);
            pitch = Mathf.Clamp(pitch - pitchInput, minimumPitch, maximumPitch);
            transform.localRotation = Quaternion.Euler(pitch, 0f, 0f);
        }
    }
}