<#--
  Peças das páginas de aviso da Via Media (info.ftl, error.ftl, login-page-expired.ftl): o ícone do estado, o
  texto e os botões, com o mesmo aspeto do resto do login. O Keycloak (tema base) desenha estas páginas só com
  um parágrafo e uma ligação, sem as classes do keycloak.v2.
-->
<#-- Ícone pequeno à esquerda da primeira linha do texto; sem tone, só o texto. -->
<#macro icon tone="ok">
  <span class="vm-status-icon vm-status-icon--${tone}" aria-hidden="true">
    <svg viewBox="0 0 24 24">
      <#if tone = "ok">
        <path d="M20 6 9 17l-5-5"/>
      <#else>
        <path d="M12 7v6"/><path d="M12 17h.01"/>
      </#if>
    </svg>
  </span>
</#macro>

<#macro text tone="">
  <div class="vm-status-row">
    <#if tone?has_content><@icon tone=tone/></#if>
    <p class="vm-status-text"><#nested></p>
  </div>
</#macro>

<#macro actions>
  <div class="vm-status-actions"><#nested></div>
</#macro>

<#macro link href label id="" primary=true>
  <a<#if id?has_content> id="${id}"</#if> href="${href}"
     class="${properties.kcButtonClass!} <#if primary>${properties.kcButtonPrimaryClass!}<#else>${properties.kcButtonSecondaryClass!}</#if> ${properties.kcButtonBlockClass!} vm-status-button">${label}</a>
</#macro>
