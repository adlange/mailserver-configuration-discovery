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
import de.adrianlange.mcd.model.MergedMailserverService;
import de.adrianlange.mcd.model.Protocol;
import de.adrianlange.mcd.model.SocketType;
import de.adrianlange.mcd.model.impl.MozillaAutoconfigMailserverServiceImpl;
import de.adrianlange.mcd.model.impl.SrvRecordMailserverServiceImpl;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


class MailserverServiceMergerTest {

  private static MozillaAutoconfigMailserverServiceImpl autoconfig( Protocol protocol, SocketType socketType,
                                                                    String host, int port ) {
    var service = new MozillaAutoconfigMailserverServiceImpl();
    service.setProtocol( protocol );
    service.setSocketType( socketType );
    service.setHost( host );
    service.setPort( port );
    service.setUsername( "%EMAILADDRESS%" );
    return service;
  }


  @Test
  void rejectsNullInput() {
    assertThrows( IllegalArgumentException.class, () -> MailserverServiceMerger.merge( null ) );
  }


  @Test
  void returnsEmptySetForEmptyInput() {
    assertTrue( MailserverServiceMerger.merge( List.of() ).isEmpty() );
  }


  @Test
  void keepsSingleServiceUnchanged() {
    var srv = new SrvRecordMailserverServiceImpl( Protocol.IMAP, SocketType.SSL, "imap.example.com", 993, 0 );
    Set<MailserverService> merged = MailserverServiceMerger.merge( List.of( srv ) );
    assertEquals( 1, merged.size() );
    assertSame( srv, merged.iterator().next() );
  }


  @Test
  void mergesSrvAndAutoconfigWithCaseInsensitiveHostAndUnknownSocketType() {
    var srv = new SrvRecordMailserverServiceImpl( Protocol.IMAP, null, "IMAP.Example.COM", 143, 10 );
    var autoconfig = autoconfig( Protocol.IMAP, SocketType.STARTTLS, "imap.example.com", 143 );

    Set<MailserverService> result = MailserverServiceMerger.merge( List.of( srv, autoconfig ) );
    assertEquals( 1, result.size() );

    var merged = assertInstanceOf( MergedMailserverService.class, result.iterator().next() );
    assertEquals( Protocol.IMAP, merged.getProtocol() );
    assertEquals( SocketType.STARTTLS, merged.getSocketType() );
    assertEquals( "imap.example.com", merged.getHost() );
    assertEquals( 143, merged.getPort() );
    assertEquals( Set.of( ConfigurationMethod.MOZILLA_AUTOCONFIG, ConfigurationMethod.RFC_6186 ),
        merged.getConfigurationMethods() );
    assertEquals( 2, merged.getSourceServices().size() );
    assertTrue( merged.getSourceServices().contains( srv ) );
    assertTrue( merged.getSourceServices().contains( autoconfig ) );
  }


  @Test
  void doesNotMergeConflictingNonNullSocketTypes() {
    var starttls = autoconfig( Protocol.SMTP, SocketType.STARTTLS, "smtp.example.com", 587 );
    var plain = new SrvRecordMailserverServiceImpl( Protocol.SMTP, SocketType.PLAIN, "smtp.example.com", 587, 0 );
    var unknown = new SrvRecordMailserverServiceImpl( Protocol.SMTP, null, "smtp.example.com", 587, 5 );

    Set<MailserverService> result = MailserverServiceMerger.merge( List.of( starttls, plain, unknown ) );
    assertEquals( 3, result.size() );
    assertTrue( result.contains( starttls ) );
    assertTrue( result.contains( plain ) );
    assertTrue( result.contains( unknown ) );
  }


  @Test
  void keepsServicesWithDifferentPortsOrProtocolsSeparate() {
    var imap = new SrvRecordMailserverServiceImpl( Protocol.IMAP, SocketType.SSL, "mail.example.com", 993, 0 );
    var pop3 = new SrvRecordMailserverServiceImpl( Protocol.POP3, SocketType.SSL, "mail.example.com", 995, 0 );

    Set<MailserverService> result = MailserverServiceMerger.merge( List.of( imap, pop3 ) );
    assertEquals( 2, result.size() );
    assertTrue( result.contains( imap ) );
    assertTrue( result.contains( pop3 ) );
  }


  @Test
  void leavesIncompleteServicesUnmerged() {
    var incomplete = new MozillaAutoconfigMailserverServiceImpl();
    incomplete.setProtocol( Protocol.IMAP );

    Set<MailserverService> result = MailserverServiceMerger.merge( List.of( incomplete ) );
    assertEquals( 1, result.size() );
    assertSame( incomplete, result.iterator().next() );
  }
}
