import http from 'k6/http';
import { check } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';

export const options = {
  vus: 1,
  duration: '10s',
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const health = http.get(`${BASE_URL}/actuator/health/liveness`);
  check(health, { 'liveness 200': (r) => r.status === 200 });

  const invoice = http.get(`${BASE_URL}/api/invoices/1`);
  check(invoice, { 'invoice 200': (r) => r.status === 200 });
}
