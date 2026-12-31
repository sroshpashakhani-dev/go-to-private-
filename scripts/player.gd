extends CharacterBody3D

@export var walk_speed := 5.0
@export var run_speed := 7.5
@export var mouse_sensitivity := 0.0025
@export var gravity := 18.0

var move_forward := false
var move_back := false
var move_left := false
var move_right := false
var running := false
var health := 100.0
var hunger := 100.0
var thirst := 100.0

@onready var head: Node3D = $Head
@onready var ray: RayCast3D = $Head/Camera3D/InteractRay

func _ready() -> void:
    Input.mouse_mode = Input.MOUSE_MODE_CAPTURED
    ray.target_position = Vector3(0, 0, -3.2)
    ray.enabled = true

func _unhandled_input(event: InputEvent) -> void:
    if event is InputEventMouseMotion and Input.mouse_mode == Input.MOUSE_MODE_CAPTURED:
        _look(event.relative)
    elif event is InputEventScreenDrag:
        _look(event.relative)
    elif event is InputEventKey and event.pressed and event.keycode == KEY_ESCAPE:
        Input.mouse_mode = Input.MOUSE_MODE_VISIBLE

func _look(delta: Vector2) -> void:
    rotate_y(-delta.x * mouse_sensitivity)
    head.rotate_x(-delta.y * mouse_sensitivity)
    head.rotation.x = clamp(head.rotation.x, deg_to_rad(-82), deg_to_rad(82))

func _physics_process(delta: float) -> void:
    var input_vec := Vector2.ZERO
    input_vec.y = float(move_forward) - float(move_back)
    input_vec.x = float(move_right) - float(move_left)
    input_vec += Input.get_vector("move_left", "move_right", "move_forward", "move_back")
    input_vec = input_vec.limit_length()
    var direction := (transform.basis * Vector3(input_vec.x, 0, -input_vec.y)).normalized()
    var speed := run_speed if running else walk_speed
    velocity.x = direction.x * speed
    velocity.z = direction.z * speed
    if not is_on_floor():
        velocity.y -= gravity * delta
    else:
        velocity.y = -0.2
    move_and_slide()
    hunger = maxf(0.0, hunger - delta * 0.035)
    thirst = maxf(0.0, thirst - delta * 0.055)
    if hunger <= 0.0 or thirst <= 0.0:
        health = maxf(0.0, health - delta * 1.2)

func interact() -> Node:
    return ray.get_collider() if ray.is_colliding() else null
