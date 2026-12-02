// VULNERABLE A PROPOSITO (laboratorio): dependencias y runtime obsoletos.
const http = require('http');
const _ = require('lodash');
const argv = require('minimist')(process.argv.slice(2));

const port = argv.port || 8080;
const page = _.template('<h1><%= title %></h1><p>Solo laboratorio. Nunca desplegar.</p>')({ title: 'Legacy Billing' });

http.createServer((req, res) => {
  if (req.url === '/healthz') {
    res.writeHead(200, { 'Content-Type': 'text/plain' });
    return res.end('ok');
  }
  res.writeHead(200, { 'Content-Type': 'text/html' });
  res.end(page);
}).listen(port, () => console.log(`billing-ui escuchando en ${port}`));
