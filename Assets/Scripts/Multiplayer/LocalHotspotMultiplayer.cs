using System;
using System.Collections.Concurrent;
using System.Collections.Generic;
using System.IO;
using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Globalization;
using System.Threading;
using UnityEngine;

namespace GoToPrivate.Multiplayer
{
    // Offline LAN play. One player hosts; up to three clients join over the same Wi-Fi/hotspot.
    // Clients enter the host phone's local IPv4 address. No internet service is used.
    public sealed class LocalHotspotMultiplayer : MonoBehaviour
    {
        private const int Port = 27841;
        private const int MaxClients = 3;
        private readonly ConcurrentQueue<string> incoming = new ConcurrentQueue<string>();
        private readonly Dictionary<string, Transform> remotePlayers = new Dictionary<string, Transform>();
        private readonly List<TcpClient> hostClients = new List<TcpClient>();
        private readonly object clientsLock = new object();
        private TcpListener listener;
        private TcpClient client;
        private NetworkStream clientStream;
        private Thread acceptThread;
        private Thread receiveThread;
        private volatile bool running;
        private bool isHost;
        private string localId;
        private string hostAddress = "192.168.1.1";
        private string status = "Offline - Solo";
        private float sendTimer;
        private Transform player;

        private void Start()
        {
            var p = GameObject.Find("Player");
            if (p != null) player = p.transform;
        }

        private void Update()
        {
            while (incoming.TryDequeue(out var line)) ApplyState(line);
            if (!running || player == null) return;
            sendTimer += Time.deltaTime;
            if (sendTimer >= 0.1f)
            {
                sendTimer = 0f;
                string packet = localId + "|" + player.position.x.ToString("F2", CultureInfo.InvariantCulture) + "|" +
                    player.position.y.ToString("F2", CultureInfo.InvariantCulture) + "|" + player.position.z.ToString("F2", CultureInfo.InvariantCulture) + "|" +
                    player.eulerAngles.y.ToString("F1", CultureInfo.InvariantCulture);
                if (isHost) Broadcast(packet, null);
                else SendToHost(packet);
            }
        }

        private void OnGUI()
        {
            if (running)
            {
                GUI.Box(new Rect(12, 130, 250, 66), "LOCAL HOTSPOT  •  " + status);
                if (GUI.Button(new Rect(22, 164, 105, 25), "LEAVE"))
                    StopNetwork();
                return;
            }

            GUI.Box(new Rect(12, 130, 270, 142), "OFFLINE MULTIPLAYER (Wi-Fi / Hotspot)");
            GUI.Label(new Rect(22, 158, 245, 20), "Host: start hotspot first, then host");
            if (GUI.Button(new Rect(22, 182, 110, 30), "HOST GAME"))
                StartHost();
            GUI.Label(new Rect(22, 216, 70, 22), "Host IP:");
            hostAddress = GUI.TextField(new Rect(82, 214, 185, 25), hostAddress);
            if (GUI.Button(new Rect(22, 243, 110, 25), "JOIN GAME"))
                StartClient();
            GUI.Label(new Rect(140, 246, 130, 22), "Up to 4 players");
        }

        private void StartHost()
        {
            try
            {
                localId = "HOST";
                listener = new TcpListener(IPAddress.Any, Port);
                listener.Start();
                running = true;
                isHost = true;
                status = "Hosting : " + Port;
                acceptThread = new Thread(AcceptLoop) { IsBackground = true };
                acceptThread.Start();
            }
            catch (Exception e) { status = "Host failed: " + e.Message; running = false; }
        }

        private void StartClient()
        {
            try
            {
                localId = Guid.NewGuid().ToString("N").Substring(0, 6);
                client = new TcpClient();
                client.NoDelay = true;
                client.Connect(hostAddress.Trim(), Port);
                clientStream = client.GetStream();
                running = true;
                isHost = false;
                status = "Connected to " + hostAddress;
                receiveThread = new Thread(() => ReadLoop(clientStream)) { IsBackground = true };
                receiveThread.Start();
            }
            catch (Exception e) { status = "Join failed: " + e.Message; StopNetwork(); }
        }

        private void AcceptLoop()
        {
            while (running)
            {
                try
                {
                    TcpClient c = listener.AcceptTcpClient();
                    lock (clientsLock)
                    {
                        if (hostClients.Count >= MaxClients) { c.Close(); continue; }
                        c.NoDelay = true;
                        hostClients.Add(c);
                    }
                    Thread t = new Thread(() => ReadHostClient(c)) { IsBackground = true };
                    t.Start();
                }
                catch { if (running) Thread.Sleep(100); }
            }
        }

        private void ReadHostClient(TcpClient c)
        {
            try
            {
                using (var reader = new StreamReader(c.GetStream(), Encoding.UTF8))
                {
                    string line;
                    while (running && (line = reader.ReadLine()) != null)
                    {
                        incoming.Enqueue(line);
                        Broadcast(line, c);
                    }
                }
            }
            catch { }
            finally
            {
                lock (clientsLock) hostClients.Remove(c);
                try { c.Close(); } catch { }
            }
        }

        private void ReadLoop(NetworkStream stream)
        {
            try
            {
                using (var reader = new StreamReader(stream, Encoding.UTF8, false, 1024, true))
                {
                    string line;
                    while (running && (line = reader.ReadLine()) != null)
                        incoming.Enqueue(line);
                }
            }
            catch { }
            if (running) incoming.Enqueue("!DISCONNECTED");
        }

        private void SendToHost(string packet)
        {
            try
            {
                if (clientStream != null && clientStream.CanWrite)
                {
                    byte[] data = Encoding.UTF8.GetBytes(packet + "\n");
                    clientStream.Write(data, 0, data.Length);
                }
            }
            catch { incoming.Enqueue("!DISCONNECTED"); }
        }

        private void Broadcast(string packet, TcpClient except)
        {
            lock (clientsLock)
            {
                for (int i = hostClients.Count - 1; i >= 0; i--)
                {
                    TcpClient c = hostClients[i];
                    if (c == except) continue;
                    try
                    {
                        byte[] data = Encoding.UTF8.GetBytes(packet + "\n");
                        NetworkStream s = c.GetStream();
                        s.Write(data, 0, data.Length);
                    }
                    catch { try { c.Close(); } catch { } hostClients.RemoveAt(i); }
                }
            }
        }

        private void ApplyState(string line)
        {
            if (line == "!DISCONNECTED") { StopNetwork(); return; }
            string[] v = line.Split('|');
            if (v.Length != 5 || v[0] == localId) return;
            if (!float.TryParse(v[1], System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture, out float x) ||
                !float.TryParse(v[2], System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture, out float y) ||
                !float.TryParse(v[3], System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture, out float z) ||
                !float.TryParse(v[4], System.Globalization.NumberStyles.Float, System.Globalization.CultureInfo.InvariantCulture, out float yaw)) return;
            if (!remotePlayers.TryGetValue(v[0], out Transform remote))
            {
                GameObject avatar = GameObject.CreatePrimitive(PrimitiveType.Capsule);
                avatar.name = "LAN Player " + v[0];
                avatar.transform.localScale = new Vector3(.65f, .9f, .65f);
                avatar.GetComponent<Collider>().enabled = false;
                avatar.GetComponent<Renderer>().material.color = new Color(.15f, .55f, .95f);
                remote = avatar.transform;
                remotePlayers.Add(v[0], remote);
            }
            remote.position = Vector3.Lerp(remote.position, new Vector3(x, y, z), .65f);
            remote.rotation = Quaternion.Euler(0, yaw, 0);
        }

        private void StopNetwork()
        {
            running = false;
            try { listener?.Stop(); } catch { }
            try { clientStream?.Close(); client?.Close(); } catch { }
            lock (clientsLock)
            {
                foreach (var c in hostClients) try { c.Close(); } catch { }
                hostClients.Clear();
            }
            foreach (var p in remotePlayers.Values) if (p != null) Destroy(p.gameObject);
            remotePlayers.Clear();
            status = "Offline - Solo";
            isHost = false;
        }

        private void OnDestroy() { StopNetwork(); }
    }
}