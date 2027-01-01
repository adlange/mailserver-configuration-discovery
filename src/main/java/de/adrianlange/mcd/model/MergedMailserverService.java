/*
 * Copyright 2022-2026 Adrian Lange
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package de.adrianlange.mcd.model;

import java.util.List;
import java.util.Set;


/**
 * A {@link MailserverService} representing two or more discovered services that refer to the same endpoint.
 */
public interface MergedMailserverService extends MailserverService {

  /**
   * Returns all configuration methods from which this merged service was discovered.
   *
   * @return Unmodifiable set of configuration methods
   */
  Set<ConfigurationMethod> getConfigurationMethods();


  /**
   * Returns the original discovered services combined into this entry.
   *
   * @return Unmodifiable list of source services
   */
  List<MailserverService> getSourceServices();
}
