package com.example.users;

/** メールアドレスがすでに登録されていることを表す例外。409 になる。 */
public class EmailAlreadyExistsException extends RuntimeException {
    
    public EmailAlreadyExistsException() {
        super("このメールアドレスはすでに登録されています");
    }
}
