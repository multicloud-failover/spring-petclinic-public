/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.springframework.samples.petclinic.system;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@ConditionalOnProperty(name = "app.demo-endpoints.enabled", havingValue = "true")
class LoadTestController {

	private static volatile long sink;

	@GetMapping("/loadtest")
	public ResponseEntity<Void> loadTest(@RequestParam(name = "ms", defaultValue = "50") long ms) {
		long acc = 0;
		long endNanos = System.nanoTime() + (ms * 1_000_000L);
		while (System.nanoTime() < endNanos) {
			acc ^= (acc << 1) + 0x9e3779b97f4a7c15L;
		}
		sink = acc;
		return ResponseEntity.noContent().build();
	}

}
