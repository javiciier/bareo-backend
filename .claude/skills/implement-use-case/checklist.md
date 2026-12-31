# Use case implementation Checklist

## Validations

- [ ] All user input DTO are anotated with the validation annotations.

## Abstractions

- [ ] The use case is abstracted into an interface in the application layer, and the implementation
  is done in the infrastructure layer.
- [ ] The service methods are abstracted into their corresponding interace in the application layer,
  and the implementation is done in the infrastructure layer.
- [ ] The controller only depends on the abstraction, never on the implementation class.

## Testing

- [ ] A test with permission exceptions is created.
- [ ] Tests to avoid null values with user inputs are implemented.
- [ ] The use case is tested using unit tests.
- [ ] The service methods are tested using unit tests.
- [ ] The controller is tested using integration tests.
- [ ] The corresponding test classes have the correct test annotations (unit, web, integration,
  architecture, etc).