import { Link } from 'react-router-dom';
import { Compass, Lock } from 'lucide-react';
import { EmptyState } from '../components/ui';
import { useAuth } from '../context/AuthContext';

export default function NotFound() {
  return (
    <div className="notfound">
      <EmptyState
        icon={Compass}
        title="Page not found"
        text="The page you are looking for does not exist."
        action={<Link to="/" className="btn btn-primary">Go home</Link>}
      />
    </div>
  );
}

export function Forbidden() {
  const { isAuthenticated } = useAuth();
  return (
    <div className="notfound">
      <EmptyState
        icon={Lock}
        title="403 — Access denied"
        text="Your account does not have permission to open this page."
        action={
          <Link to={isAuthenticated ? '/app' : '/login'} className="btn btn-primary">
            {isAuthenticated ? 'Back to dashboard' : 'Sign in'}
          </Link>
        }
      />
    </div>
  );
}
