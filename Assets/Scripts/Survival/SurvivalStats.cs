using UnityEngine;

namespace GoToPrivate.Survival
{
    [System.Serializable]
    public sealed class SurvivalStats : MonoBehaviour
    {
        [SerializeField] private float maxHealth = 100f;
        [SerializeField] private float maxHunger = 100f;
        [SerializeField] private float maxThirst = 100f;
        [SerializeField] private float hungerDrainPerMinute = 1.5f;
        [SerializeField] private float thirstDrainPerMinute = 2.5f;

        public float Health { get; private set; }
        public float Hunger { get; private set; }
        public float Thirst { get; private set; }

        private void Awake()
        {
            Health = maxHealth;
            Hunger = maxHunger;
            Thirst = maxThirst;
        }

        private void Update()
        {
            float minute = Time.deltaTime / 60f;
            Hunger = Mathf.Max(0f, Hunger - hungerDrainPerMinute * minute);
            Thirst = Mathf.Max(0f, Thirst - thirstDrainPerMinute * minute);
            if (Hunger <= 0f || Thirst <= 0f)
                Health = Mathf.Max(0f, Health - 2f * Time.deltaTime);
        }

        public void Heal(float amount) => Health = Mathf.Clamp(Health + amount, 0f, maxHealth);
        public void Eat(float amount) => Hunger = Mathf.Clamp(Hunger + amount, 0f, maxHunger);
        public void Drink(float amount) => Thirst = Mathf.Clamp(Thirst + amount, 0f, maxThirst);
        public void Damage(float amount) => Health = Mathf.Max(0f, Health - amount);
    }
}