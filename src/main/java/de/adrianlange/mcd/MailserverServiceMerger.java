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
package de.adrianlange.mcd;

import de.adrianlange.mcd.model.ConfigurationMethod;
import de.adrianlange.mcd.model.MailserverService;
import de.adrianlange.mcd.model.Protocol;
import de.adrianlange.mcd.model.SocketType;
import de.adrianlange.mcd.model.impl.MergedMailserverServiceImpl;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;


/**
 * Merges discovered {@link MailserverService} entries that describe the same endpoint.
 */
public class MailserverServiceMerger {

  private MailserverServiceMerger() {
  }


  /**
   * Merges services that share the same protocol, case-insensitive host, and port when their socket types do not
   * conflict (a {@code null} socket type is compatible with a known socket type). Entries that cannot be merged are
   * returned unchanged.
   *
   * @param services Discovered mailserver services to merge
   * @return A set containing merged and unmerged services
   */
  public static Set<MailserverService> merge( Collection<? extends MailserverService> services ) {
    if( services == null )
      throw new IllegalArgumentException( "Services must not be null!" );

    Map<EndpointKey, List<MailserverService>> byEndpoint = new LinkedHashMap<>();
    List<MailserverService> result = new ArrayList<>();

    for( MailserverService service : services ) {
      if( service == null )
        continue;
      if( service.getProtocol() == null || service.getHost() == null || service.getPort() == null ) {
        result.add( service );
        continue;
      }
      var key = EndpointKey.of( service );
      byEndpoint.computeIfAbsent( key, k -> new ArrayList<>() ).add( service );
    }

    for( List<MailserverService> group : byEndpoint.values() ) {
      result.addAll( mergeGroup( group ) );
    }

    return new LinkedHashSet<>( result );
  }


  private static List<MailserverService> mergeGroup( List<MailserverService> group ) {
    if( group.size() == 1 )
      return group;

    Map<SocketType, List<MailserverService>> bySocketType = new LinkedHashMap<>();
    List<MailserverService> unknownSocket = new ArrayList<>();

    for( MailserverService service : group ) {
      if( service.getSocketType() == null )
        unknownSocket.add( service );
      else
        bySocketType.computeIfAbsent( service.getSocketType(), k -> new ArrayList<>() ).add( service );
    }

    if( bySocketType.isEmpty() )
      return List.of( buildMerged( null, unknownSocket ) );

    if( bySocketType.size() == 1 ) {
      var entry = bySocketType.entrySet().iterator().next();
      List<MailserverService> combined = new ArrayList<>( entry.getValue() );
      combined.addAll( unknownSocket );
      if( combined.size() == 1 )
        return combined;
      return List.of( buildMerged( entry.getKey(), combined ) );
    }

    // Multiple distinct non-null socket types exist for the same endpoint: merge within each known socket type and
    // keep unknown-socket entries separate because they cannot be unambiguously attributed to one transport mode.
    List<MailserverService> merged = new ArrayList<>();
    for( Map.Entry<SocketType, List<MailserverService>> entry : bySocketType.entrySet() ) {
      List<MailserverService> bucket = entry.getValue();
      if( bucket.size() == 1 )
        merged.add( bucket.get( 0 ) );
      else
        merged.add( buildMerged( entry.getKey(), bucket ) );
    }
    if( unknownSocket.size() == 1 )
      merged.add( unknownSocket.get( 0 ) );
    else if( unknownSocket.size() > 1 )
      merged.add( buildMerged( null, unknownSocket ) );

    return merged;
  }


  private static MailserverService buildMerged( SocketType socketType, List<MailserverService> sources ) {
    var orderedSources = new ArrayList<>( sources );
    orderedSources.sort( Comparator.comparing( MailserverService::getConfigurationMethod,
        Comparator.nullsLast( Comparator.naturalOrder() ) ) );

    var first = orderedSources.get( 0 );
    Set<ConfigurationMethod> methods = EnumSet.noneOf( ConfigurationMethod.class );
    for( MailserverService source : orderedSources ) {
      if( source.getConfigurationMethod() != null )
        methods.add( source.getConfigurationMethod() );
    }
    var normalizedHost = first.getHost().toLowerCase( Locale.ROOT );
    return new MergedMailserverServiceImpl( first.getProtocol(), socketType, normalizedHost, first.getPort(),
        methods, orderedSources );
  }


  private record EndpointKey( Protocol protocol, String host, Integer port ) {
    static EndpointKey of( MailserverService service ) {
      return new EndpointKey(
          service.getProtocol(),
          service.getHost().toLowerCase( Locale.ROOT ),
          service.getPort()
      );
    }
  }
}
