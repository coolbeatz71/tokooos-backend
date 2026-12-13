# Security

| Rule | Why |
| --- | --- |
| Logs record an account identifier, never a name, address, or token | Logs are widely readable and retained |
| Credentials are never logged at any level | A credential in a log is a breach requiring rotation |
| Sign-in errors do not reveal whether an account exists | Otherwise sign-in is an enumeration oracle |
| Authorisation is checked in the slice, and admin and client slices are separate packages | An annotation must not be the only separation |
| Member uploads are untrusted bytes | Validate by inspecting content, never by extension. Re-encode images, which also strips location metadata |
| The storage key is generated, never taken from the client | A client-supplied path is a traversal attempt waiting to happen |
| A size limit is enforced before a byte is read | Otherwise a large body is accepted and then rejected |
| Secrets come from the environment | Never a properties file, never a test fixture, never a comment |

Never read, echo, or copy the contents of an environment file into output,
a commit, or a message. If a credential appears in the conversation, say it
needs rotating and do not repeat it.

Local coordinates for a member are stored coarsely, as a city or region,
and only with consent. A feature that helps members meet is also a feature
that tells a stranger where someone lives.
