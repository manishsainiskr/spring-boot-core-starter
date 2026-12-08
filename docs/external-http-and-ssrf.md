# External HTTP & SSRF Guard

- `SsrfGuard`: Permits only `http`/`https` schemes and resolves DNS to block loopback, link-local (`169.254.0.0/16` metadata), RFC1918 site-local, multicast, and CGNAT (`100.64.0.0/10`) destinations.
- `ResilientExternalHttpClient`: Wraps Spring `RestClient` (with `X-Correlation-ID` propagation and connect/read timeouts) with Resilience4j `CircuitBreaker` and `Retry`.
