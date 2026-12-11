---
name: location-privacy
description: Implement opt-in weather and location privacy.
---
No GPS/IP inference by default. Accept manual approximate city coordinates, disclose provider and cadence, use timeouts and offline state, round coordinates before requesting weather. Never transmit personal records. Require user consent before enabling any new provider, and verify real API responses. Maintain attribution and provider terms; test disable/re-enable and offline safe mode.
