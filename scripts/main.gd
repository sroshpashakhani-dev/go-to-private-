extends Node3D

const PlayerScript = preload("res://scripts/player.gd")
var player: CharacterBody3D
var player_visual: MeshInstance3D
var skin_index := 0
var cosmetic_type := 0
var theme_index := 0
var weapon_visual: MeshInstance3D
var vehicle: Node3D
var in_vehicle := false
var wall_color := Color(0.42, 0.29, 0.17)
const COSMETIC_COUNT := 5000
const THEME_NAMES := ["ICE", "NATURE", "FIRE"]
const THEME_HUES := [0.55, 0.29, 0.045]
var inventory := {"Wood": 0, "Stone": 0, "Fiber": 0}
var status_label: Label
var inventory_label: Label
var message_label: Label
var message_timer := 0.0

func _ready() -> void:
    _make_world()
    _make_vehicle()
    _make_player()
    _make_hud()
    _load_game()
    _apply_skin()
    _message("ISLAND SURVIVAL  •  Gather resources and build a shelter")

func _process(delta: float) -> void:
    status_label.text = "HP %d     FOOD %d     WATER %d" % [int(player.health), int(player.hunger), int(player.thirst)]
    inventory_label.text = "WOOD %d   STONE %d   FIBER %d" % [inventory.Wood, inventory.Stone, inventory.Fiber]
    if in_vehicle and is_instance_valid(vehicle):
        vehicle.global_position = player.global_position - player.global_transform.basis.z * 1.25
        vehicle.rotation.y = player.rotation.y
    if message_timer > 0.0:
        message_timer -= delta
        if message_timer <= 0.0:
            message_label.text = ""

func _make_world() -> void:
    var env_node := WorldEnvironment.new()
    var env := Environment.new()
    env.background_mode = Environment.BG_SKY
    env.sky = Sky.new()
    env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
    env.ambient_light_color = Color(0.72, 0.82, 0.95)
    env.ambient_light_energy = 0.8
    env_node.environment = env
    add_child(env_node)
    var sun := DirectionalLight3D.new()
    sun.rotation_degrees = Vector3(-48, -32, 0)
    sun.shadow_enabled = true
    sun.light_energy = 1.3
    add_child(sun)
    _box("Ocean", Vector3(0,-1.8,0), Vector3(180,1,180), Color(0.035,0.27,0.39), false)
    _box("Island", Vector3(0,-0.25,0), Vector3(62,2,62), Color(0.72,0.61,0.39), true)
    _box("Grassland", Vector3(0,0.72,0), Vector3(48,0.35,48), Color(0.20,0.38,0.19), true)
    for i in range(18):
        var a := TAU * float(i) / 18.0
        var p := Vector3(cos(a)*16.0, 0.9, sin(a)*16.0)
        _tree(p)
    _resource("Tree", Vector3(0,1.7,-5), Color(0.28,0.15,0.08), "Wood")
    _resource("Stone", Vector3(4,1.3,-3), Color(0.38,0.42,0.44), "Stone")
    _resource("Bush", Vector3(-4,1.3,-3), Color(0.18,0.42,0.14), "Fiber")
    _resource("Tree", Vector3(7,1.7,5), Color(0.28,0.15,0.08), "Wood")
    _resource("Stone", Vector3(-8,1.3,4), Color(0.38,0.42,0.44), "Stone")

func _box(label: String, pos: Vector3, size: Vector3, color: Color, solid: bool) -> void:
    var root: Node3D = StaticBody3D.new() if solid else Node3D.new()
    root.name = label
    root.position = pos
    var mesh := BoxMesh.new()
    mesh.size = size
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mat.roughness = 0.95
    mesh.material = mat
    var visual := MeshInstance3D.new()
    visual.mesh = mesh
    root.add_child(visual)
    if solid:
        var col := CollisionShape3D.new()
        var shape := BoxShape3D.new()
        shape.size = size
        col.shape = shape
        root.add_child(col)
    add_child(root)

func _tree(pos: Vector3) -> void:
    _resource("Tree", pos + Vector3(0,0.8,0), Color(0.28,0.15,0.08), "Wood")
    var crown := MeshInstance3D.new()
    var sphere := SphereMesh.new()
    sphere.radius = 1.5
    sphere.height = 3.0
    var mat := StandardMaterial3D.new()
    mat.albedo_color = Color(0.10,0.27,0.12)
    sphere.material = mat
    crown.mesh = sphere
    crown.position = pos + Vector3(0,3.0,0)
    add_child(crown)

func _resource(label: String, pos: Vector3, color: Color, kind: String) -> void:
    var body := StaticBody3D.new()
    body.name = label
    body.position = pos
    body.set_meta("resource_type", kind)
    var mesh := BoxMesh.new()
    mesh.size = Vector3(1.0,2.0,1.0)
    var mat := StandardMaterial3D.new()
    mat.albedo_color = color
    mesh.material = mat
    var visual := MeshInstance3D.new()
    visual.mesh = mesh
    body.add_child(visual)
    var col := CollisionShape3D.new()
    var shape := BoxShape3D.new()
    shape.size = Vector3(1.0,2.0,1.0)
    col.shape = shape
    body.add_child(col)
    add_child(body)

func _make_player() -> void:
    player = CharacterBody3D.new()
    player.set_script(PlayerScript)
    player.position = Vector3(0,2.5,8)
    var capsule := CollisionShape3D.new()
    var cs := CapsuleShape3D.new()
    cs.radius = 0.38
    cs.height = 1.8
    capsule.shape = cs
    capsule.position.y = 0.9
    player.add_child(capsule)
    player_visual = MeshInstance3D.new()
    var body_mesh := CapsuleMesh.new()
    body_mesh.radius = 0.38
    body_mesh.height = 1.8
    player_visual.mesh = body_mesh
    player_visual.position.y = 0.9
    player.add_child(player_visual)
    var head := Node3D.new()
    head.name = "Head"
    head.position.y = 1.58
    player.add_child(head)
    var camera := Camera3D.new()
    camera.name = "Camera3D"
    camera.current = true
    head.add_child(camera)
    weapon_visual = MeshInstance3D.new()
    var weapon_mesh := BoxMesh.new()
    weapon_mesh.size = Vector3(0.14, 0.13, 0.62)
    weapon_visual.mesh = weapon_mesh
    weapon_visual.position = Vector3(0.30, -0.22, -0.48)
    camera.add_child(weapon_visual)
    var ray := RayCast3D.new()
    ray.name = "InteractRay"
    ray.target_position = Vector3(0,0,-3.2)
    camera.add_child(ray)
    add_child(player)

func _make_hud() -> void:
    var layer := CanvasLayer.new()
    add_child(layer)
    var panel := ColorRect.new()
    panel.position = Vector2(16,16)
    panel.size = Vector2(460,48)
    panel.color = Color(0.02,0.06,0.08,0.72)
    layer.add_child(panel)
    status_label = Label.new()
    status_label.position = Vector2(12,12)
    status_label.add_theme_font_size_override("font_size",20)
    panel.add_child(status_label)
    inventory_label = Label.new()
    inventory_label.position = Vector2(22,74)
    inventory_label.add_theme_font_size_override("font_size",18)
    layer.add_child(inventory_label)
    message_label = Label.new()
    message_label.position = Vector2(330,100)
    message_label.size = Vector2(620,42)
    message_label.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
    message_label.add_theme_font_size_override("font_size",20)
    layer.add_child(message_label)
    _button(layer,"↑",Vector2(34,-150),Vector2(64,64),func(): player.move_forward=true,func(): player.move_forward=false)
    _button(layer,"↓",Vector2(34,-72),Vector2(64,64),func(): player.move_back=true,func(): player.move_back=false)
    _button(layer,"←",Vector2(-42,-111),Vector2(64,64),func(): player.move_left=true,func(): player.move_left=false)
    _button(layer,"→",Vector2(110,-111),Vector2(64,64),func(): player.move_right=true,func(): player.move_right=false)
    _button(layer,"RUN",Vector2(-130,-80),Vector2(100,60),func(): player.running=true,func(): player.running=false)
    var use := Button.new()
    use.text = "USE"
    use.anchor_left = 1
    use.anchor_right = 1
    use.anchor_top = 1
    use.anchor_bottom = 1
    use.position = Vector2(-130,-155)
    use.size = Vector2(100,60)
    layer.add_child(use)
    use.pressed.connect(_interact)
    var build := Button.new()
    build.text = "BUILD"
    build.anchor_left = 1
    build.anchor_right = 1
    build.anchor_top = 1
    build.anchor_bottom = 1
    build.position = Vector2(-130,-230)
    build.size = Vector2(100,60)
    layer.add_child(build)
    build.pressed.connect(_build)
    var skin := Button.new()
    skin.text = "SKIN"
    skin.anchor_left = 1
    skin.anchor_right = 1
    skin.anchor_top = 1
    skin.anchor_bottom = 1
    skin.position = Vector2(-245,-230)
    skin.size = Vector2(100,60)
    layer.add_child(skin)
    skin.pressed.connect(_cycle_skin)
    var type_button := Button.new()
    type_button.text = "TYPE"
    type_button.anchor_left = 1
    type_button.anchor_right = 1
    type_button.anchor_top = 1
    type_button.anchor_bottom = 1
    type_button.position = Vector2(-360,-230)
    type_button.size = Vector2(100,60)
    layer.add_child(type_button)
    type_button.pressed.connect(_cycle_cosmetic_type)
    var theme_button := Button.new()
    theme_button.text = "SET"
    theme_button.anchor_left = 1
    theme_button.anchor_right = 1
    theme_button.anchor_top = 1
    theme_button.anchor_bottom = 1
    theme_button.position = Vector2(-360,-155)
    theme_button.size = Vector2(100,60)
    layer.add_child(theme_button)
    theme_button.pressed.connect(_cycle_theme)
    var car_button := Button.new()
    car_button.text = "CAR"
    car_button.anchor_left = 1
    car_button.anchor_right = 1
    car_button.anchor_top = 1
    car_button.anchor_bottom = 1
    car_button.position = Vector2(-475,-230)
    car_button.size = Vector2(100,60)
    layer.add_child(car_button)
    car_button.pressed.connect(_toggle_vehicle)
    var save := Button.new()
    save.text = "SAVE"
    save.anchor_left = 1
    save.anchor_right = 1
    save.anchor_top = 1
    save.anchor_bottom = 1
    save.position = Vector2(-245,-155)
    save.size = Vector2(100,60)
    layer.add_child(save)
    save.pressed.connect(_save_game)

func _button(layer: CanvasLayer, caption: String, offset: Vector2, size: Vector2, down: Callable, up: Callable) -> void:
    var b := Button.new()
    b.text = caption
    b.anchor_top = 1
    b.anchor_bottom = 1
    b.position = Vector2(30,-20) + offset
    b.size = size
    layer.add_child(b)
    b.button_down.connect(down)
    b.button_up.connect(up)

func _interact() -> void:
    var target: Node = player.interact()
    if target and target.has_meta("resource_type"):
        var kind: String = target.get_meta("resource_type")
        inventory[kind] += 3 if kind == "Wood" else 2
        target.queue_free()
        _message("Collected %s" % kind)
    else:
        _message("Aim at a nearby resource and press USE")

func _build() -> void:
    if inventory.Wood < 6 or inventory.Stone < 2:
        _message("Need 6 Wood + 2 Stone")
        return
    inventory.Wood -= 6
    inventory.Stone -= 2
    var pos := player.global_position - player.global_transform.basis.z * 3.5
    pos.y = 1.0
    _box("ShelterFoundation",pos,Vector3(3.8,0.35,3.8),wall_color,true)
    _message("Foundation built")

func _message(value: String) -> void:
    message_label.text = value
    message_timer = 3.0

func _cycle_skin() -> void:
    skin_index = (skin_index + 1) % COSMETIC_COUNT
    _apply_skin()
    _save_game()
    _message("FREE COSMETIC %d / %d" % [skin_index + 1, COSMETIC_COUNT])

func _apply_skin() -> void:
    if not is_instance_valid(player_visual):
        return
    var hue := fposmod(THEME_HUES[theme_index] + float(skin_index % 100) * 0.003, 1.0)
    var color := Color.from_hsv(hue, 0.78, 0.95)
    var material := StandardMaterial3D.new()
    material.albedo_color = color
    material.roughness = 0.82
    if cosmetic_type == 0:
        player_visual.set_surface_override_material(0, material)
    elif cosmetic_type == 1 and is_instance_valid(weapon_visual):
        weapon_visual.material_override = material
    elif cosmetic_type == 2:
        wall_color = color

func _cycle_cosmetic_type() -> void:
    cosmetic_type = (cosmetic_type + 1) % 3
    _apply_skin()
    var labels := ["CLOTHING", "WEAPON", "WALL"]
    _message("%s cosmetics • 5000 free variants" % labels[cosmetic_type])

func _cycle_theme() -> void:
    theme_index = (theme_index + 1) % THEME_NAMES.size()
    _apply_skin()
    _message("%s set selected" % THEME_NAMES[theme_index])

func _make_vehicle() -> void:
    vehicle = Node3D.new()
    vehicle.name = "SurvivalCar"
    vehicle.position = Vector3(6, 1.0, 7)
    add_child(vehicle)
    var body := MeshInstance3D.new()
    var body_mesh := BoxMesh.new()
    body_mesh.size = Vector3(2.0, 0.65, 3.5)
    body.mesh = body_mesh
    var paint := StandardMaterial3D.new()
    paint.albedo_color = Color(0.16, 0.22, 0.28)
    paint.metallic = 0.55
    body.material_override = paint
    body.position.y = 0.65
    vehicle.add_child(body)
    var cabin := MeshInstance3D.new()
    var cabin_mesh := BoxMesh.new()
    cabin_mesh.size = Vector3(1.65, 0.8, 1.65)
    cabin.mesh = cabin_mesh
    cabin.position = Vector3(0, 1.32, -0.25)
    cabin.material_override = paint
    vehicle.add_child(cabin)
    for x in [-0.98, 0.98]:
        for z in [-1.12, 1.12]:
            var wheel := MeshInstance3D.new()
            var wheel_mesh := CylinderMesh.new()
            wheel_mesh.top_radius = 0.42
            wheel_mesh.bottom_radius = 0.42
            wheel_mesh.height = 0.24
            wheel.mesh = wheel_mesh
            wheel.rotation.z = PI / 2.0
            wheel.position = Vector3(x, 0.38, z)
            var rubber := StandardMaterial3D.new()
            rubber.albedo_color = Color(0.035, 0.035, 0.04)
            wheel.material_override = rubber
            vehicle.add_child(wheel)

func _toggle_vehicle() -> void:
    in_vehicle = not in_vehicle
    if in_vehicle:
        vehicle.global_position = player.global_position - player.global_transform.basis.z * 1.25
        player.walk_speed = 13.0
        player.run_speed = 18.0
        _message("Vehicle mode ON • use movement controls")
    else:
        player.walk_speed = 5.0
        player.run_speed = 7.5
        _message("Vehicle mode OFF")

func _save_game() -> void:
    var data := ConfigFile.new()
    data.set_value("player", "position", player.global_position)
    data.set_value("player", "health", player.health)
    data.set_value("player", "hunger", player.hunger)
    data.set_value("player", "thirst", player.thirst)
    data.set_value("player", "skin", skin_index)
    data.set_value("player", "theme", theme_index)
    data.set_value("inventory", "wood", inventory.Wood)
    data.set_value("inventory", "stone", inventory.Stone)
    data.set_value("inventory", "fiber", inventory.Fiber)
    var error := data.save("user://island_server_save.cfg")
    _message("World saved" if error == OK else "Save failed")

func _load_game() -> void:
    var data := ConfigFile.new()
    if data.load("user://island_server_save.cfg") != OK:
        return
    player.global_position = data.get_value("player", "position", player.global_position)
    player.health = float(data.get_value("player", "health", 100.0))
    player.hunger = float(data.get_value("player", "hunger", 100.0))
    player.thirst = float(data.get_value("player", "thirst", 100.0))
    skin_index = clampi(int(data.get_value("player", "skin", 0)), 0, COSMETIC_COUNT - 1)
    theme_index = clampi(int(data.get_value("player", "theme", 0)), 0, THEME_NAMES.size() - 1)
    inventory.Wood = int(data.get_value("inventory", "wood", 0))
    inventory.Stone = int(data.get_value("inventory", "stone", 0))
    inventory.Fiber = int(data.get_value("inventory", "fiber", 0))

func _notification(what: int) -> void:
    if what == NOTIFICATION_WM_CLOSE_REQUEST and is_instance_valid(player):
        var data := ConfigFile.new()
        data.set_value("player", "position", player.global_position)
        data.set_value("player", "health", player.health)
        data.set_value("player", "hunger", player.hunger)
        data.set_value("player", "thirst", player.thirst)
        data.set_value("player", "skin", skin_index)
        data.set_value("inventory", "wood", inventory.Wood)
        data.set_value("inventory", "stone", inventory.Stone)
        data.set_value("inventory", "fiber", inventory.Fiber)
        data.save("user://island_server_save.cfg")
