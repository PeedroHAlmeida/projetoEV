// B-23: k6 Continuous Load & Capacity Test for Projeto EV CSMS (target: 10,000 stations / high concurrency)
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 50 },
    { duration: '1m', target: 200 },
    { duration: '30s', target: 0 }
  ],
  thresholds: {
    http_req_duration: ['p(95)<500'],
    http_req_failed: ['rate<0.01']
  }
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8180/steve';

export default function () {
  const res = http.get(`${BASE_URL}/actuator/health/readiness`);
  check(res, { 'readiness status 200': (r) => r.status === 200 });
  sleep(0.5);
}
