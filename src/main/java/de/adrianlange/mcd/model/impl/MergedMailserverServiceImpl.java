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
package de.adrianlange.mcd.model.impl;

import de.adrianlange.mcd.model.ConfigurationMethod;
import de.adrianlange.mcd.model.MailserverService;
import de.adrianlange.mcd.model.MergedMailserverService;
import de.adrianlange.mcd.model.Protocol;
import de.adrianlange.mcd.model.SocketType;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;


public class MergedMailserverServiceImpl extends AbstractMailserverService implements MergedMailserverService {

  private final Set<ConfigurationMethod> configurationMethods;

  private final List<MailserverService> sourceServices;


  public MergedMailserverServiceImpl( Protocol protocol, SocketType socketType, String host, Integer port,
                                      Set<ConfigurationMethod> configurationMethods,
                                      List<MailserverService> sourceServices ) {

    super( configurationMethods.isEmpty() ? null : configurationMethods.iterator().next(),
        protocol, socketType, host, port );
    this.configurationMethods = Collections.unmodifiableSet( new LinkedHashSet<>( configurationMethods ) );
    this.sourceServices = List.copyOf( sourceServices );
  }


  @Override
  public Set<ConfigurationMethod> getConfigurationMethods() {
    return configurationMethods;
  }


  @Override
  public List<MailserverService> getSourceServices() {
    return sourceServices;
  }


  @Override
  public String toString() {
    var sb = new StringBuilder( super.toString() );
    sb.append( ", configurationMethods=" ).append( configurationMethods );
    sb.append( ", sourceServices=" ).append( sourceServices.size() );
    return sb.toString();
  }


  @Override
  public boolean equals( Object o ) {
    if( this == o )
      return true;
    if( o == null || getClass() != o.getClass() )
      return false;
    if( !super.equals( o ) )
      return false;
    MergedMailserverServiceImpl that = (MergedMailserverServiceImpl) o;
    return Objects.equals( configurationMethods, that.configurationMethods )
        && Objects.equals( sourceServices, that.sourceServices );
  }


  @Override
  public int hashCode() {
    return Objects.hash( super.hashCode(), configurationMethods, sourceServices );
  }
}
