package com.etendoerp.webhookevents;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.net.HttpURLConnection;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.lang3.StringUtils;
import org.apache.log4j.Logger;
import org.openbravo.base.provider.OBProvider;
import org.openbravo.base.secureApp.VariablesSecureApp;
import org.openbravo.client.kernel.RequestContext;
import org.openbravo.dal.core.OBContext;
import org.openbravo.dal.service.OBDal;
import org.openbravo.model.ad.alert.Alert;
import org.openbravo.model.ad.access.Role;
import org.openbravo.model.ad.access.User;
import org.openbravo.model.ad.system.Client;
import org.openbravo.model.common.enterprise.Organization;
import org.openbravo.test.base.TestConstants;

import com.etendoerp.webhookevents.data.DefinedWebHook;
import com.etendoerp.webhookevents.data.DefinedWebhookParam;
import com.etendoerp.webhookevents.data.DefinedwebhookAccess;
import com.etendoerp.webhookevents.data.DefinedwebhookRole;
import com.etendoerp.webhookevents.data.DefinedwebhookToken;
import com.etendoerp.webhookevents.services.WebhookServiceHandler;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.openbravo.dal.security.SecurityChecker;


public class WebhookUtils {
  private static final Logger log4j = Logger.getLogger(WebhookSetupTest.class);

  static final String ALERT_RULE = "1000013"; // Products without defined price
  static final String EXPECTED_TOKEN_NAME = "Etendo token";
  static final String PARAM_NAME = "name";
  static final String PARAM_DESCRIPTION = "description";
  static final String PARAM_RULE = "rule";
  static final String PARAM_NO_REQUIRED = "noRequired";
  static final String WEBHOOK_NAME = "Alert";
  static final String WEBHOOK_DESCRIPTION = "Create an alert with custom message";
  static final String WEBHOOK_JAVACLASS = "com.etendoerp.webhookevents.ad_alert.AdAlertWebhookService";
  static final String WEBHOOK_EVENTCLASS = "JAVA";
  static final String ERROR_MSG_NOT_ALLOW = "Entity smfwhe_definedwebhook may only have instances with client 0";

  /**
   * Creates a new DefinedwebhookToken and sets its attributes.
   *
   * @return the created DefinedwebhookToken.
   */
  public DefinedwebhookToken createApiToken() {
    DefinedwebhookToken token = OBProvider.getInstance().get(DefinedwebhookToken.class);
    Client client = OBDal.getInstance().get(Client.class, TestConstants.Clients.SYSTEM);
    Organization org = OBDal.getInstance().get(Organization.class, TestConstants.Orgs.MAIN);
    User user = OBDal.getInstance().get(User.class, TestConstants.Users.SYSTEM);

    try {
      token.setName(EXPECTED_TOKEN_NAME);
      // Get the System User Role
      token.setUserRole(user.getADUserRolesList().get(0));
      token.setClient(client);
      token.setOrganization(org);
      token.setCreatedBy(user);

      OBDal.getInstance().save(token);
      OBDal.getInstance().flush();
      OBDal.getInstance().refresh(token);
    } catch (Exception e) {
      log4j.error(e.getMessage());
      fail(e.getMessage());
    }
    return token;
  }

/**
   * Creates a new DefinedWebHook and sets its attributes.
   *
   * @param clientID
   *     the ID of the client to associate with the new webhook.
   * @param orgID
   *     the ID of the organization to associate with the new webhook.
   * @param userID
   *     the ID of the user to associate with the new webhook.
   * @return the created DefinedWebHook.
   */
  public DefinedWebHook createWebhook(String clientID, String orgID, String userID) {
    DefinedWebHook webHook = OBProvider.getInstance().get(DefinedWebHook.class);

    Client client = OBDal.getInstance().get(Client.class, clientID);
    Organization org = OBDal.getInstance().get(Organization.class, orgID);
    User user = OBDal.getInstance().get(User.class, userID);

    try {
      webHook.setName(WEBHOOK_NAME);
      webHook.setClient(client);
      webHook.setOrganization(org);
      webHook.setCreatedBy(user);
      webHook.setDescription(WEBHOOK_DESCRIPTION);
      webHook.setJavaClass(WEBHOOK_JAVACLASS);
      webHook.setEventClass(WEBHOOK_EVENTCLASS);
      webHook.setAllowGroupAccess(true);

      OBDal.getInstance().save(webHook);
      OBDal.getInstance().flush();
      OBDal.getInstance().refresh(webHook);
    } catch (Exception e) {
      log4j.error(e.getMessage());
      fail(e.getMessage());
    }
    return webHook;
  }

  /**
   *
   * Creates a new DefinedWebHook, sets its attributes, and checks if the current user has write access to the DefinedWebHook instance.
   * If the user does not have write access, a security exception will be thrown.
   *
   * @param clientID
   *     the ID of the client to associate with the new webhook.
   * @param orgID
   *     the ID of the organization to associate with the new webhook.
   * @param userID
   *     the ID of the user to associate with the new webhook.
   */
  public void createWebhookThrowError(String clientID, String orgID, String userID) {
    DefinedWebHook webHook = OBProvider.getInstance().get(DefinedWebHook.class);
    Client client = OBDal.getInstance().get(Client.class, clientID);
    Organization org = OBDal.getInstance().get(Organization.class, orgID);
    User user = OBDal.getInstance().get(User.class, userID);
    webHook.setName(WEBHOOK_NAME);
    webHook.setClient(client);
    webHook.setOrganization(org);
    webHook.setCreatedBy(user);
    webHook.setDescription(WEBHOOK_DESCRIPTION);
    webHook.setJavaClass(WEBHOOK_JAVACLASS);
    webHook.setEventClass(WEBHOOK_EVENTCLASS);
    webHook.setAllowGroupAccess(true);

    SecurityChecker.getInstance().checkWriteAccess(webHook);
  }

  /**
   * Creates a new DefinedWebhookParam associated with the given webhook and sets its attributes.
   *
   * @param webhook
   *     the DefinedWebHook to associate with the new webhook parameter.
   * @param name
   *     the name of the webhook parameter.
   * @param isRequired
   *     whether the webhook parameter is required.
   * @return the created DefinedWebhookParam.
   */
  public DefinedWebhookParam createWebhookParam(DefinedWebHook webhook, String name, boolean isRequired) {
    DefinedWebhookParam webhookParam = OBProvider.getInstance().get(DefinedWebhookParam.class);
    Client client = OBDal.getInstance().get(Client.class, TestConstants.Clients.SYSTEM);
    Organization org = OBDal.getInstance().get(Organization.class, TestConstants.Orgs.MAIN);
    User user = OBDal.getInstance().get(User.class, TestConstants.Users.SYSTEM);

    try {
      webhookParam.setName(name);
      webhookParam.setSmfwheDefinedwebhook(webhook);
      webhookParam.setClient(client);
      webhookParam.setOrganization(org);
      webhookParam.setCreatedBy(user);
      webhookParam.setRequired(isRequired);

      OBDal.getInstance().save(webhookParam);
      OBDal.getInstance().flush();
      OBDal.getInstance().refresh(webhookParam);
    } catch (Exception e) {
      log4j.error(e.getMessage());
      fail(e.getMessage());
    }
    return webhookParam;
  }

  /**
   * Creates a new DefinedwebhookAccess associated with the given webhook and token, and sets its attributes.
   *
   * @param webhook
   *     the DefinedWebHook to associate with the new webhook access.
   * @param token
   *     the DefinedwebhookToken to associate with the new webhook access.
   * @return the created DefinedwebhookAccess.
   */
  public DefinedwebhookAccess createWebhookAccess(DefinedWebHook webhook, DefinedwebhookToken token) {
    DefinedwebhookAccess webhookAccess = OBProvider.getInstance().get(DefinedwebhookAccess.class);
    Client client = OBDal.getInstance().get(Client.class, TestConstants.Clients.FB_GRP);
    Organization org = OBDal.getInstance().get(Organization.class, TestConstants.Orgs.MAIN);
    User user = OBDal.getInstance().get(User.class, TestConstants.Users.ADMIN);

    try {
      webhookAccess.setSmfwheDefinedwebhook(webhook);
      webhookAccess.setClient(client);
      webhookAccess.setOrganization(org);
      webhookAccess.setCreatedBy(user);
      webhookAccess.setSmfwheDefinedwebhookToken(token);

      OBDal.getInstance().save(webhookAccess);
      OBDal.getInstance().flush();
      OBDal.getInstance().refresh(webhookAccess);
    } catch (Exception e) {
      log4j.error(e.getMessage());
      fail(e.getMessage());
    }
    return webhookAccess;
  }

  /**
   * Creates a new DefinedwebhookRole associated with the given webhook and sets its attributes.
   *
   * @param webhook
   *     the DefinedWebHook to associate with the new webhook role.
   * @return the created DefinedwebhookRole.
   */
  public DefinedwebhookRole createWebhookRole(DefinedWebHook webhook) {
    DefinedwebhookRole webhookRole = OBProvider.getInstance().get(DefinedwebhookRole.class);
    Client client = OBDal.getInstance().get(Client.class, TestConstants.Clients.FB_GRP);
    Organization org = OBDal.getInstance().get(Organization.class, TestConstants.Orgs.MAIN);
    User user = OBDal.getInstance().get(User.class, TestConstants.Users.ADMIN);
    Role role = OBDal.getInstance().get(Role.class, TestConstants.Roles.FB_GRP_ADMIN);

    try {
      webhookRole.setSmfwheDefinedwebhook(webhook);
      webhookRole.setClient(client);
      webhookRole.setOrganization(org);
      webhookRole.setCreatedBy(user);
      webhookRole.setRole(role);

      OBDal.getInstance().save(webhookRole);
      OBDal.getInstance().flush();
      OBDal.getInstance().refresh(webhookRole);
    } catch (Exception e) {
      log4j.error(e.getMessage());
      fail(e.getMessage());
    }
    return webhookRole;
  }

  /**
   * Sends a GET request to the webhooks servlet and returns the response. The servlet is invoked
   * in-process with a mocked request and response, so no running Tomcat is needed: these tests run
   * in CI jobs that install Etendo without starting it. As a real request does, the call ends by
   * committing and closing its DAL session, so the test reads and deletes its records in a fresh
   * session; the caller's OBContext is restored, because the servlet switches it to the token's user.
   *
   * @param name
   *     the name parameter for the request.
   * @param apiKey
   *     the API key parameter for the request.
   * @param description
   *     the description parameter for the request.
   * @param rule
   *     the rule parameter for the request.
   * @return a WebhookHttpResponse containing the response code and message.
   */
  public WebhookHttpResponse sendGetRequest(String name, String apiKey, String description,
      String rule) {
    Map<String, String> params = new LinkedHashMap<>();
    params.put("name", name);
    params.put("apikey", apiKey);
    if (StringUtils.isNotBlank(description)) {
      params.put("description", description);
    }
    params.put("rule", rule);
    Map<String, String[]> parameterMap = new LinkedHashMap<>();
    params.forEach((key, value) -> parameterMap.put(key, new String[] { value }));

    HttpServletRequest request = mock(HttpServletRequest.class);
    when(request.getPathInfo()).thenReturn("/");
    when(request.getParameterMap()).thenReturn(parameterMap);
    when(request.getParameter(anyString())).thenAnswer(inv -> params.get(inv.<String> getArgument(0)));

    HttpServletResponse response = mock(HttpServletResponse.class);
    AtomicInteger status = new AtomicInteger(HttpURLConnection.HTTP_OK);
    doAnswer(inv -> {
      status.set(inv.getArgument(0));
      return null;
    }).when(response).setStatus(anyInt());
    StringWriter body = new StringWriter();

    OBContext callerContext = OBContext.getOBContext();
    try {
      when(response.getWriter()).thenReturn(new PrintWriter(body, true));
      new WebhookServiceHandler().doGet(request, response);

      JsonNode jsonNode = new ObjectMapper().readTree(body.toString());
      String field = status.get() == HttpURLConnection.HTTP_OK ? "created" : "message";
      return new WebhookHttpResponse(status.get(), jsonNode.get(field).asText());
    } catch (Exception e) {
      log4j.error(e.getMessage());
      fail(e.getMessage());
    } finally {
      OBDal.getInstance().commitAndClose();
      OBContext.setOBContext(callerContext);
    }
    return null;
  }

  /**
   * Sets up the OBContext for the system user.
   * This includes setting the user, role, client, and organization, and updating the RequestContext with a VariablesSecureApp instance.
   */
  public void setupUserAdmin() {
    OBContext.setOBContext(TestConstants.Users.ADMIN, TestConstants.Roles.FB_GRP_ADMIN,
        TestConstants.Clients.FB_GRP, TestConstants.Orgs.ESP_NORTE);
    VariablesSecureApp vsa = new VariablesSecureApp(
        OBContext.getOBContext().getUser().getId(),
        OBContext.getOBContext().getCurrentClient().getId(),
        OBContext.getOBContext().getCurrentOrganization().getId(),
        OBContext.getOBContext().getRole().getId()
    );
    RequestContext.get().setVariableSecureApp(vsa);
  }

  /**
   * Sets up the OBContext for the admin user.
   * This includes setting the user, role, client, and organization, and updating the RequestContext with a VariablesSecureApp instance.
   */
  public void setupUserSystem() {
    OBContext.setOBContext(TestConstants.Users.SYSTEM, TestConstants.Roles.SYS_ADMIN,
        TestConstants.Clients.SYSTEM, TestConstants.Orgs.MAIN);
    VariablesSecureApp vsa = new VariablesSecureApp(
        OBContext.getOBContext().getUser().getId(),
        OBContext.getOBContext().getCurrentClient().getId(),
        OBContext.getOBContext().getCurrentOrganization().getId(),
        OBContext.getOBContext().getRole().getId()
    );
    RequestContext.get().setVariableSecureApp(vsa);
  }

  /**
   * Asserts that the webhook parameters match the expected values.
   *
   * @param name
   *     the expected name of the webhook parameter.
   * @param description
   *     the expected description of the webhook parameter.
   * @param rule
   *     the expected rule of the webhook parameter.
   */
  public void assertWebhookParams(String name, String description, String rule) {
    assertEquals(PARAM_NAME, name);
    assertEquals(PARAM_DESCRIPTION, description);
    assertEquals(PARAM_RULE, rule);
  }

  /**
   * Asserts that the webhook parameters match the expected values, including an optional non-required parameter.
   *
   * @param name
   *     the expected name of the webhook parameter.
   * @param description
   *     the expected description of the webhook parameter.
   * @param rule
   *     the expected rule of the webhook parameter.
   * @param paramNoRequired
   *     the expected value of the non-required parameter.
   */
  public void assertWebhookParams(String name, String description, String rule, String paramNoRequired) {
    assertEquals(PARAM_NAME, name);
    assertEquals(PARAM_DESCRIPTION, description);
    assertEquals(PARAM_RULE, rule);
    assertEquals(PARAM_NO_REQUIRED, paramNoRequired);

  }

  private final List<Object> objectsToDelete = new ArrayList<>();

  public void addObjectToDelete(Object object) {
    objectsToDelete.add(object);
  }

  /**
   * Deletes all objects in the objectsToDelete list.
   * For each object, if it is an instance of DefinedWebHook, it sets up the system user context,
   * otherwise, it sets up the admin user context. Then it removes the object from the database and flushes the session.
   */
  public void deleteAll() {
    for (Object object : objectsToDelete) {
      if (object != null) {
        Runnable setupUser = shouldBeSystem(object) ?
            this::setupUserSystem : this::setupUserAdmin;
        setupUser.run();
        OBDal.getInstance().remove(object);
        OBDal.getInstance().flush();
      }
    }
    objectsToDelete.clear();
  }

  /**
   * Returns whether the object should be associated with the system user.
   * @param object the object to check.
   * @return true if the object should be associated with the system user, false otherwise.
   */
  private static boolean shouldBeSystem(Object object) {
    return object instanceof DefinedWebHook
        || object instanceof DefinedWebhookParam
        || object instanceof DefinedwebhookToken
        || object instanceof Alert;
  }

}
