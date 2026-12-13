import type { ReactNode, SVGProps } from 'react';

const icon = (children: ReactNode) =>
  function Icon(props: SVGProps<SVGSVGElement>) {
    return (
      <svg
        viewBox="0 0 24 24"
        width="20"
        height="20"
        fill="none"
        stroke="currentColor"
        strokeWidth="1.7"
        strokeLinecap="round"
        strokeLinejoin="round"
        aria-hidden="true"
        {...props}
      >
        {children}
      </svg>
    );
  };

export const CartIcon = icon(
  <>
    <path d="M2.5 3.5h2.7l2.3 11h10.8l2.2-8H6" />
    <circle cx="9.5" cy="19.5" r="1.4" />
    <circle cx="17" cy="19.5" r="1.4" />
  </>,
);
export const GridIcon = icon(<path d="M4 4h7v7H4zM13 4h7v7h-7zM4 13h7v7H4zM13 13h7v7h-7z" />);
export const ReceiptIcon = icon(<path d="M6 3h12v18l-3-2-3 2-3-2-3 2zM9 8h6M9 12h6" />);
export const BoxIcon = icon(<path d="M3 7.5 12 3l9 4.5v9L12 21l-9-4.5zM3 7.5l9 4.5 9-4.5M12 12v9" />);
export const TagIcon = icon(
  <>
    <path d="M3 12V4h8l10 10-7 7z" />
    <circle cx="7.5" cy="8.5" r="1.3" />
  </>,
);
export const UserIcon = icon(
  <>
    <circle cx="12" cy="8" r="4" />
    <path d="M4 21c1-4.5 4-6.5 8-6.5s7 2 8 6.5" />
  </>,
);
export const LogoutIcon = icon(<path d="M10 4H4v16h6M15 8l4 4-4 4M19 12H9" />);
export const TrashIcon = icon(<path d="M4 7h16M9 7V4h6v3M6.5 7l1 13h9l1-13M10 11v5M14 11v5" />);
export const HomeIcon = icon(<path d="M3 11 12 3.5 21 11M5.5 9.5V20h13V9.5M10 20v-6h4v6" />);
export const CupIcon = icon(<path d="M5 9h11v6a5 5 0 0 1-5 5h-1a5 5 0 0 1-5-5zM16 10h1.5a2.5 2.5 0 0 1 0 5H16M8 3v3M12 3v3" />);
export const LampIcon = icon(<path d="M9 3h6l4 8H5zM12 11v9M8 20.5h8" />);
export const ChipIcon = icon(
  <path d="M7 7h10v10H7zM10 10h4v4h-4zM10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4" />,
);
export const BallIcon = icon(
  <>
    <circle cx="12" cy="12" r="9" />
    <path d="M5.5 5.8c4 3 4 9.4 0 12.4M18.5 5.8c-4 3-4 9.4 0 12.4" />
  </>,
);
