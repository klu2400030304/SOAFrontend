// The ONLY backend address the frontend uses: the API Gateway.
// The gateway forwards each request to the right microservice (found through Eureka).
export const API_BASE_URL = 'http://localhost:8080';
