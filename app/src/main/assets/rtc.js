/* StyleConnect: WebRTC-обёртка, общая для Windows-приложения и Android (WebView). */
window.SC_ICE = [
  { urls: ["stun:stun.l.google.com:19302", "stun:stun1.l.google.com:19302"] },
  { urls: ["turn:openrelay.metered.ca:80", "turn:openrelay.metered.ca:443", "turns:openrelay.metered.ca:443?transport=tcp"], username: "openrelayproject", credential: "openrelayproject" },
];
window.createRtc = function (o) {
  const pc = new RTCPeerConnection({ iceServers: o.ice || window.SC_ICE });
  let local = null, remoteSet = false; const queue = [];
  pc.onicecandidate = (e) => e.candidate && o.onCandidate && o.onCandidate(e.candidate.toJSON());
  pc.ontrack = (e) => o.onRemote && o.onRemote(e.streams[0]);
  pc.onconnectionstatechange = () => o.onState && o.onState(pc.connectionState);
  const flush = async () => { remoteSet = true; for (const c of queue.splice(0)) { try { await pc.addIceCandidate(c); } catch (_) {} } };
  return {
    async start() {
      local = await navigator.mediaDevices.getUserMedia({ audio: { echoCancellation: true, noiseSuppression: true }, video: o.video ? { facingMode: "user", width: 640, height: 480 } : false });
      local.getTracks().forEach((t) => pc.addTrack(t, local));
      return local;
    },
    async offer() { const d = await pc.createOffer(); await pc.setLocalDescription(d); return { type: d.type, sdp: d.sdp }; },
    async answer(off) { await pc.setRemoteDescription(off); await flush(); const d = await pc.createAnswer(); await pc.setLocalDescription(d); return { type: d.type, sdp: d.sdp }; },
    async setAnswer(a) { await pc.setRemoteDescription(a); await flush(); },
    async addCand(c) { if (remoteSet) { try { await pc.addIceCandidate(c); } catch (_) {} } else queue.push(c); },
    mute(on) { local && local.getAudioTracks().forEach((t) => (t.enabled = !on)); },
    camera(on) { local && local.getVideoTracks().forEach((t) => (t.enabled = on)); },
    close() { try { local && local.getTracks().forEach((t) => t.stop()); } catch (_) {} try { pc.close(); } catch (_) {} },
  };
};
