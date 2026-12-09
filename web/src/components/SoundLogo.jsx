import React from 'react';

export default function SoundLogo({ size = 38, variant = 'dark' }) {
  const isDark = variant === 'dark';
  // 'dark' = dark background, white icon (for use on light pages)
  // 'light' = transparent background, white icon (for use on dark panels)
  // 'outline' = light background, dark icon (for use in auth headers)
  const isLight = variant === 'light';

  const bgColor = isLight ? 'rgba(255,255,255,0.1)' : isDark ? '#111110' : '#FFFFFF';
  const iconColor = isLight ? '#FFFFFF' : isDark ? '#FFFFFF' : '#111110';
  const borderStyle = isLight ? '1px solid rgba(255,255,255,0.2)' : 'none';

  return (
    <div
      style={{
        width: size,
        height: size,
        minWidth: size,
        borderRadius: size > 40 ? 12 : 10,
        backgroundColor: bgColor,
        border: borderStyle,
        display: 'grid',
        placeItems: 'center',
        boxShadow: isDark ? '0 2px 8px rgba(17,17,16,0.18)' : 'none',
        transition: 'transform 0.2s ease',
      }}
      className="sound-brand-mark"
    >
      <svg
        width={Math.round(size * 0.62)}
        height={Math.round(size * 0.62)}
        viewBox="0 0 24 24"
        fill="none"
        xmlns="http://www.w3.org/2000/svg"
      >
        <path
          d="M4 14.5C4 16.9853 6.01472 19 8.5 19H14C16.7614 19 19 16.7614 19 14C19 11.2386 16.7614 9 14 9H10C7.23858 9 5 6.76142 5 4C5 2.5 6 1.5 8 1.5"
          stroke={iconColor}
          strokeWidth="2.2"
          strokeLinecap="round"
          strokeLinejoin="round"
        />
        <circle cx="19" cy="5" r="2" fill={iconColor} />
      </svg>
    </div>
  );
}
