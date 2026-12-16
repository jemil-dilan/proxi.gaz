/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

public final class Constants {

  public static final String DEMO = "demo";
  public static final String PATH_DEMO = "/demo";
  public static final String PATH_DEMO_ID = PATH_DEMO + "/{demoId}";
  public static final String PATH_ADMIN_AUTH = "/admin/auth";
  public static final String PATH_ADMIN_LOGIN = PATH_ADMIN_AUTH + "/login";
  public static final String PATH_ADMIN_AUTH_ROLE = PATH_ADMIN_AUTH + "/**";
  public static final String PATH_ADMIN_VENDORS = "/admin/vendors/**";
  public static final String PATH_ADMIN_AUDIT_LOG = "/admin/audit-log";
  public static final String PATH_ADMIN_BRANDS = "/admin/brands/**";
  public static final String PATH_ADMIN_SETTINGS = "/admin/settings";
  public static final String PATH_VENDORS_NEARBY = "/vendors/nearby";
  public static final String PATH_ORDERS_QUOTE = "/orders/quote";
  public static final String PATH_ORDERS = "/orders";
  public static final String PATH_ORDER_PUBLIC_REF = "/orders/*";
  public static final String PATH_ORDER_CANCEL = "/orders/*/cancel";
  public static final String PATH_ORDER_RECEPTION = "/orders/*/reception";
  public static final String PATH_VENDOR_SESSION = "/vendor/**";
  public static final String FIELDS_TO_EXTRACT_CODE = "fieldsToExtractCode";
  public static final String FIELDS_TO_EXTRACT_1 = "fieldsToExtract_1";
  public static final String FIELDS_TO_EXTRACT_2 = "fieldsToExtract_2";

  private Constants() {}
}
