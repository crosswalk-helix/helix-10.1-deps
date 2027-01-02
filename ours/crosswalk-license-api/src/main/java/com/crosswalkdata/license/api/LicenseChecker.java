/* SPDX-FileCopyrightText: Copyright (c) 2027 CrossWalk Data
 * SPDX-License-Identifier: Apache-2.0
 */
package com.crosswalkdata.license.api;

import java.nio.file.Path;
import java.util.Optional;

/**
 * The service a licence checker provides, found with {@link java.util.ServiceLoader} (a
 * {@code META-INF/services/com.crosswalkdata.license.api.LicenseChecker} entry). The platform reaches a checker only
 * through this interface and gives it only {@link #configure}'s folder and product name.
 *
 * <p>A checker only answers whether CrossWalk's own licensed add-ons may be used ({@link #entitlement}). The platform
 * never asks a checker whether it may start, run, be changed or be redistributed, and it keeps working, unchanged,
 * when no checker is installed ({@link NoLicenseChecker}).
 *
 * <p>Implementations must be thread-safe. {@link #status()} and {@link #entitlement} are called often and should be
 * cheap; a checker caches what it reads.
 */
public interface LicenseChecker {
  /** Where the licence file and the checker's own files live, and the product name used in messages. Called once. */
  void configure( Path licenseFolder, String productName );

  /** The licence as last read. */
  LicenseSnapshot status();

  /** Reads the licence again now and returns it. */
  LicenseSnapshot reload();

  /** The answer for one entitlement id (for example a licensed plugin's id). Never null. */
  EntitlementAnswer entitlement( String entitlementId );

  /** The request code of an install that was started and not yet completed or cancelled. */
  Optional<String> pendingRequest();

  /** Starts an install with a licence key and returns the request code to send to the licence portal. */
  String request( String licenseKey ) throws LicenseCheckException;

  /** Completes an install with the activation code from the portal and returns the licence now in force. */
  LicenseSnapshot activate( String activationCode ) throws LicenseCheckException;

  /** Forgets the pending request, if any. */
  void cancel();

  /** The readable facts of an activation code (for update checks), without installing it; empty when it isn't one. */
  Optional<ActivationInfo> describe( String activationCode );

  /** A short name for logs, e.g. the checker's product and version. */
  default String name() {
    return getClass().getName();
  }
}
