import type { Metadata, Viewport } from 'next'
import './globals.css'

export const metadata: Metadata = {
  title: 'SafeScan — Emergency Medical ID',
  description: 'Instant emergency medical ID card & QR profile for paramedics & first responders.',
  manifest: '/manifest.json',
  appleWebApp: {
    capable: true,
    statusBarStyle: 'black-translucent',
    title: 'SafeScan',
  },
}

export const viewport: Viewport = {
  themeColor: '#090e17',
  width: 'device-width',
  initialScale: 1,
  maximumScale: 1,
  userScalable: false,
  viewportFit: 'cover',
}

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="en">
      <head>
        <link rel="preconnect" href="https://fonts.googleapis.com" />
        <link rel="preconnect" href="https://fonts.gstatic.com" crossOrigin="anonymous" />
        <link href="https://fonts.googleapis.com/css2?family=Barlow:wght@400;500;600;700;800;900&display=swap" rel="stylesheet" />
        <link rel="manifest" href="/manifest.json" />
        <meta name="theme-color" content="#090e17" />

        {/* iOS PWA meta tags */}
        <meta name="apple-mobile-web-app-capable" content="yes" />
        <meta name="apple-mobile-web-app-status-bar-style" content="black-translucent" />
        <meta name="apple-mobile-web-app-title" content="SafeScan" />
        <link rel="apple-touch-icon" href="/icon-192.png" />
        <link rel="icon" type="image/png" sizes="192x192" href="/icon-192.png" />
        <link rel="icon" type="image/png" sizes="512x512" href="/icon-512.png" />

        <script dangerouslySetInnerHTML={{ __html: `
          (function() {
            function enforceMobileViewport() {
              var meta = document.querySelector('meta[name="viewport"]');
              if (!meta) {
                meta = document.createElement('meta');
                meta.name = 'viewport';
                document.head.appendChild(meta);
              }
              meta.setAttribute('content', 'width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no, viewport-fit=cover');

              try {
                var isTouch = (navigator.maxTouchPoints > 0) || (window.matchMedia && window.matchMedia('(pointer: coarse)').matches);
                var vw = window.innerWidth || document.documentElement.clientWidth || 0;
                var screenMin = Math.min(window.screen.width || 9999, window.outerWidth || 9999);
                var vvScale = (window.visualViewport && window.visualViewport.scale) ? window.visualViewport.scale : 1;
                var isForcedDesktop = isTouch && vw >= 720 && (screenMin <= 540 || vvScale < 0.72);
                if (isForcedDesktop) {
                  var realW = (screenMin >= 280 && screenMin <= 540) ? screenMin : (vvScale < 0.75 ? vw * vvScale : 390);
                  var ratio = Math.min(2.6, Math.max(1.35, vw / Math.max(340, realW)));
                  document.documentElement.classList.add('safescan-touch-desktop-fix');
                  document.documentElement.style.fontSize = Math.round(16 * ratio) + 'px';
                } else {
                  document.documentElement.classList.remove('safescan-touch-desktop-fix');
                  document.documentElement.style.fontSize = '';
                }
              } catch (e) {}
            }
            enforceMobileViewport();
            window.addEventListener('resize', enforceMobileViewport);
            window.addEventListener('orientationchange', enforceMobileViewport);
            if (window.visualViewport) {
              window.visualViewport.addEventListener('resize', enforceMobileViewport);
            }
          })();

          if ('caches' in window) {
            caches.keys().then(function(names) {
              names.forEach(function(n) {
                if (n === 'safescan-v1' || n === 'safescan-v2' || n === 'safescan-v3') {
                  caches.delete(n);
                }
              });
            }).catch(function() {});
          }

          if ('serviceWorker' in navigator) {
            var hadController = !!navigator.serviceWorker.controller;
            navigator.serviceWorker.addEventListener('controllerchange', function() {
              if (!hadController) return;
              try {
                if (!sessionStorage.getItem('safescan_sw_reloaded')) {
                  sessionStorage.setItem('safescan_sw_reloaded', '1');
                  window.location.reload();
                }
              } catch (e) {}
            });
            window.addEventListener('load', function() {
              navigator.serviceWorker.register('/sw.js', { updateViaCache: 'none' }).then(function(reg) {
                reg.update();
              }).catch(function() {});
            });
          }
        `}} />
      </head>
      <body>
        {children}
      </body>
    </html>
  )
}
