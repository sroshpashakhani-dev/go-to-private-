extends Node

const PORT := 2456
const MAX_CLIENTS := 3
var game_root: Node3D
var local_player: CharacterBody3D
var peers: Dictionary = {}
var send_clock := 0.0
var status_label: Label

func _ready() -> void:
    game_root = get_parent() as Node3D
    local_player = game_root.get_node_or_null("Player") as CharacterBody3D
    _make_network_ui()
    multiplayer.peer_connected.connect(_on_peer_connected)
    multiplayer.peer_disconnected.connect(_on_peer_disconnected)
    multiplayer.connected_to_server.connect(func(): _set_status("Connected to hotspot host"))
    multiplayer.connection_failed.connect(func(): _set_status("Connection failed — check host IP"))
    multiplayer.server_disconnected.connect(func(): _set_status("Host disconnected"))

func _process(delta: float) -> void:
    if multiplayer.multiplayer_peer == null or multiplayer.multiplayer_peer is OfflineMultiplayerPeer:
        return
    if not is_instance_valid(local_player):
        local_player = game_root.get_node_or_null("Player") as CharacterBody3D
        if local_player == null:
            return
    send_clock += delta
    if send_clock >= 0.10:
        send_clock = 0.0
        rpc("receive_player_state", multiplayer.get_unique_id(), local_player.global_position, local_player.rotation.y)

func _make_network_ui() -> void:
    var layer := CanvasLayer.new()
    layer.name = "LAN_UI"
    add_child(layer)
    var panel := PanelContainer.new()
    panel.anchor_left = 1.0
    panel.anchor_right = 1.0
    panel.offset_left = -250
    panel.offset_right = -12
    panel.offset_top = 12
    panel.offset_bottom = 150
    layer.add_child(panel)
    var column := VBoxContainer.new()
    panel.add_child(column)
    var title := Label.new()
    title.text = "LOCAL MULTIPLAYER"
    column.add_child(title)
    var ip := LineEdit.new()
    ip.name = "HostIP"
    ip.placeholder_text = "Host IP (e.g. 192.168.43.1)"
    ip.text = "192.168.43.1"
    column.add_child(ip)
    var buttons := HBoxContainer.new()
    column.add_child(buttons)
    var host := Button.new()
    host.text = "HOST"
    host.pressed.connect(start_host)
    buttons.add_child(host)
    var join := Button.new()
    join.text = "JOIN"
    join.pressed.connect(func(): join_host(ip.text.strip_edges()))
    buttons.add_child(join)
    status_label = Label.new()
    status_label.text = "Same Wi-Fi / hotspot required"
    column.add_child(status_label)

func start_host() -> void:
    var peer := ENetMultiplayerPeer.new()
    var error := peer.create_server(PORT, MAX_CLIENTS)
    if error != OK:
        _set_status("Host error: %s" % error)
        return
    multiplayer.multiplayer_peer = peer
    _set_status("Hosting LAN game on port %d" % PORT)

func join_host(address: String) -> void:
    if address.is_empty():
        _set_status("Enter the host phone's hotspot IP")
        return
    var peer := ENetMultiplayerPeer.new()
    var error := peer.create_client(address, PORT)
    if error != OK:
        _set_status("Join error: %s" % error)
        return
    multiplayer.multiplayer_peer = peer
    _set_status("Connecting to %s..." % address)

func _on_peer_connected(id: int) -> void:
    _set_status("Player %d joined" % id)

func _on_peer_disconnected(id: int) -> void:
    if peers.has(id):
        peers[id].queue_free()
        peers.erase(id)
    _set_status("Player %d left" % id)

@rpc("any_peer", "call_remote", "unreliable")
func receive_player_state(peer_id: int, pos: Vector3, yaw: float) -> void:
    if peer_id == multiplayer.get_unique_id():
        return
    if not peers.has(peer_id):
        var avatar := CharacterBody3D.new()
        avatar.name = "RemotePlayer_%d" % peer_id
        var mesh := MeshInstance3D.new()
        var capsule := CapsuleMesh.new()
        capsule.radius = 0.38
        capsule.height = 1.8
        var material := StandardMaterial3D.new()
        material.albedo_color = Color(0.15, 0.55, 0.95)
        capsule.material = material
        mesh.mesh = capsule
        mesh.position.y = 0.9
        avatar.add_child(mesh)
        game_root.add_child(avatar)
        peers[peer_id] = avatar
    var remote: Node3D = peers[peer_id]
    remote.global_position = pos
    remote.rotation.y = yaw

func _set_status(value: String) -> void:
    if is_instance_valid(status_label):
        status_label.text = value
