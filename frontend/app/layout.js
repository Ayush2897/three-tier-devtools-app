import './globals.css';

export const metadata = {
  title: 'DevTools Toolbox',
  description: 'JSON formatter, Base64, IP subnet calculator and more',
};

export default function RootLayout({ children }) {
  return (
    <html lang="en">
      <body>{children}</body>
    </html>
  );
}
