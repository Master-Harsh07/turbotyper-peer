const { PeerServer } = require("peer");
const port = process.env.PORT || 9000;
PeerServer({ port, path: "/", proxied: true, allow_discovery: false, corsOptions: { origin: true } });
console.log("PeerJS server running on port " + port);
