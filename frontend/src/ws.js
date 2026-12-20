import { Client } from '@stomp/stompjs';

// Creates a STOMP client. The JWT is sent in the CONNECT headers; the server
// validates it and knows which user this socket belongs to. We then subscribe
// to our private queues: /user/queue/messages and /user/queue/notifications.
export function connectWebSocket(token, { onMessage, onNotification }) {
  const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
  const client = new Client({
    brokerURL: `${protocol}//${window.location.host}/ws`,
    connectHeaders: { Authorization: `Bearer ${token}` },
    reconnectDelay: 3000,
    onConnect: () => {
      client.subscribe('/user/queue/messages', (frame) => onMessage(JSON.parse(frame.body)));
      client.subscribe('/user/queue/notifications', (frame) => onNotification(JSON.parse(frame.body)));
    },
  });
  client.activate();
  return client;
}

export function sendChatMessage(client, receiverUsername, content) {
  client.publish({
    destination: '/app/chat.send',
    body: JSON.stringify({ receiverUsername, content }),
  });
}
