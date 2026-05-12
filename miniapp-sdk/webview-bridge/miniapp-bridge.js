/**
 * Обмен событиями между MiniApp (WebView) и Host-приложением через postMessage.
 * Соответствует контракту из ТЗ (MINIAPP_READY, CLOSE_MINIAPP, NAVIGATE_BACK, ERROR).
 *
 * Использование в Host iframe/WebView после загрузки:
 *   MiniAppBridge.hostSide(iframe.contentWindow).on('MINIAPP_READY', handler);
 * Внутри MiniApp:
 *   MiniAppBridge.miniappSide(window.parent).emit({ type: 'CLOSE_MINIAPP' });
 */
(function (global) {
  'use strict';

  var PROTOCOL = 'miniapp-bridge';
  var DEFAULT_ORIGIN = '*';

  function isBridgeEnvelope(data) {
    return (
      data &&
      typeof data === 'object' &&
      data.protocol === PROTOCOL &&
      typeof data.type === 'string'
    );
  }

  function Peer(targetWindow, selfWindow, trustedOriginConfig) {
    this._target = targetWindow;
    this._self = selfWindow || (typeof window !== 'undefined' ? window : null);
    this._trustedOrigin = trustedOriginConfig;
    this._handlers = {};
    this._onMessageBound = this._onMessage.bind(this);
    if (this._self && this._self.addEventListener) {
      this._self.addEventListener('message', this._onMessageBound, false);
    }
  }

  Peer.prototype.destroy = function () {
    if (this._self && this._self.removeEventListener) {
      this._self.removeEventListener('message', this._onMessageBound, false);
    }
    this._handlers = {};
  };

  Peer.prototype._allowOrigin = function (origin) {
    if (
      !this._trustedOrigin ||
      this._trustedOrigin === DEFAULT_ORIGIN ||
      this._trustedOrigin === '*'
    ) {
      return true;
    }
    if (typeof this._trustedOrigin === 'string') {
      return origin === this._trustedOrigin;
    }
    if (typeof this._trustedOrigin === 'function') {
      return this._trustedOrigin(origin);
    }
    if (Array.isArray(this._trustedOrigin)) {
      return this._trustedOrigin.indexOf(origin) >= 0;
    }
    return false;
  };

  Peer.prototype._onMessage = function (evt) {
    if (!evt || !evt.data || !this._allowOrigin(evt.origin || '')) {
      return;
    }
    if (!isBridgeEnvelope(evt.data)) {
      return;
    }
    var type = evt.data.type;
    var list = this._handlers[type];
    if (!list) {
      return;
    }
    for (var i = 0; i < list.length; i++) {
      try {
        list[i](evt.data.payload, evt);
      } catch (_) {}
    }
  };

  Peer.prototype.emit = function (evt) {
    if (!evt || typeof evt !== 'object' || typeof evt.type !== 'string') {
      return;
    }
    var envelope = {
      protocol: PROTOCOL,
      type: evt.type,
      payload: evt.payload !== undefined ? evt.payload : null,
    };
    var origin = evt.origin || DEFAULT_ORIGIN;
    if (this._target && this._target.postMessage) {
      this._target.postMessage(envelope, origin);
    }
  };

  Peer.prototype.on = function (type, handler) {
    if (!handler) return this;
    if (!this._handlers[type]) this._handlers[type] = [];
    this._handlers[type].push(handler);
    return this;
  };

  Peer.prototype.off = function (type, handler) {
    if (!this._handlers[type]) return this;
    if (!handler) {
      delete this._handlers[type];
      return this;
    }
    this._handlers[type] = this._handlers[type].filter(function (h) {
      return h !== handler;
    });
    return this;
  };

  var api = {
    PROTOCOL: PROTOCOL,

    emitError: function (peerOrTarget, message, extra) {
      var peer =
        peerOrTarget && peerOrTarget.emit
          ? peerOrTarget
          : api.miniappSide(peerOrTarget);
      peer.emit({
        type: 'ERROR',
        payload: Object.assign({}, extra, {
          message: message,
        }),
      });
    },

    hostSide: function (iframeWindow, trustedOrigin, selfWin) {
      return new Peer(iframeWindow, selfWin || null, trustedOrigin);
    },

    miniappSide: function (parentWindow, trustedOrigin, selfWin) {
      return new Peer(parentWindow, selfWin || null, trustedOrigin);
    },

    presets: Object.freeze({
      MINIAPP_READY: 'MINIAPP_READY',
      CLOSE_MINIAPP: 'CLOSE_MINIAPP',
      NAVIGATE_BACK: 'NAVIGATE_BACK',
      ERROR: 'ERROR',
      AUTH_FAILED_MESSAGE: Object.freeze({
        code: 'AUTH_FAILED',
        message: 'Authorization failed',
      }),
    }),
  };

  global.MiniAppBridge = api;
})(typeof globalThis !== 'undefined' ? globalThis : this);
